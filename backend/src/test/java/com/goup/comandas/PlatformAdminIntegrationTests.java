package com.goup.comandas;

import com.goup.comandas.auth.repository.RefreshTokenRepository;
import com.goup.comandas.auth.security.JwtTokenService;
import com.goup.comandas.tenant.entity.Tenant;
import com.goup.comandas.tenant.repository.TenantRepository;
import com.goup.comandas.user.entity.User;
import com.goup.comandas.user.entity.UserRole;
import com.goup.comandas.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {"app.jwt.secret=test_secret_with_at_least_32_characters_123456", "logging.level.root=WARN"})
class PlatformAdminIntegrationTests {
    @Container @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JwtTokenService tokens;
    @Autowired TenantRepository tenants;
    @Autowired UserRepository users;
    @Autowired RefreshTokenRepository refreshTokens;
    @Autowired PasswordEncoder passwords;
    @Autowired JdbcTemplate jdbc;

    private User platformAdmin;
    private User tenantAdmin;
    private Tenant tenant;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM audit_logs"); refreshTokens.deleteAll(); users.deleteAll(); tenants.deleteAll();
        Tenant platform = tenants.save(Tenant.create("Plataforma", "goup-platform"));
        platformAdmin = users.save(User.create(platform, "Dono", "dono@goup.local", passwords.encode("senhaDoDono123"), UserRole.SUPER_ADMIN));
        tenant = tenants.save(Tenant.create("Primeiro", "primeiro"));
        tenantAdmin = users.save(User.create(tenant, "Admin", "admin@primeiro.local", passwords.encode("senhaDoAdmin123"), UserRole.ADMIN));
    }

    @Test
    void superAdminCreatesTenantAndOnlyPlatformCanManageIt() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"dono@goup.local\",\"password\":\"senhaDoDono123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.role").value("SUPER_ADMIN"));
        String result = mvc.perform(post("/api/v1/platform/tenants").header("Authorization", bearer(platformAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Café Centro\",\"slug\":\"cafe-centro\",\"adminName\":\"Maria\",\"adminEmail\":\"maria@cafe.local\",\"adminPassword\":\"segredo123456\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.adminEmail").value("maria@cafe.local"))
                .andExpect(jsonPath("$.adminPassword").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        UUID createdId = UUID.fromString(mapper.readTree(result).get("id").stringValue());
        assertThat(users.findAllByEmailIgnoreCase("maria@cafe.local")).hasSize(1);
        assertThat(passwords.matches("segredo123456", users.findAllByEmailIgnoreCase("maria@cafe.local").getFirst().getPasswordHash())).isTrue();
        mvc.perform(get("/api/v1/platform/tenants").header("Authorization", bearer(platformAdmin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/api/v1/platform/tenants/{id}", createdId).header("Authorization", bearer(tenantAdmin)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/products").header("Authorization", bearer(platformAdmin)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/users").header("Authorization", bearer(tenantAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Intruso\",\"email\":\"intruso@primeiro.local\",\"password\":\"12345678\",\"role\":\"SUPER_ADMIN\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_USER_ROLE"));
    }

    @Test
    void blockingTenantRevokesAccessWithoutDeletingData() throws Exception {
        String oldAccess = bearer(tenantAdmin);
        mvc.perform(patch("/api/v1/platform/tenants/{id}/status", tenant.getId()).header("Authorization", bearer(platformAdmin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mvc.perform(get("/api/v1/auth/me").header("Authorization", oldAccess))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@primeiro.local\",\"password\":\"senhaDoAdmin123\"}"))
                .andExpect(status().isUnauthorized());
        assertThat(users.findById(tenantAdmin.getId())).isPresent();
        mvc.perform(patch("/api/v1/platform/tenants/{id}/status", tenant.getId()).header("Authorization", bearer(platformAdmin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(true));
        mvc.perform(get("/api/v1/auth/me").header("Authorization", oldAccess))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void resetsAdminPasswordOnlyWithinTargetTenant() throws Exception {
        String oldAccess = bearer(tenantAdmin);
        mvc.perform(patch("/api/v1/platform/tenants/{id}/admins/{adminId}/password", tenant.getId(), tenantAdmin.getId())
                        .header("Authorization", bearer(platformAdmin)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"novaSenha123456\"}"))
                .andExpect(status().isNoContent());
        assertThat(passwords.matches("novaSenha123456", users.findById(tenantAdmin.getId()).orElseThrow().getPasswordHash())).isTrue();
        mvc.perform(get("/api/v1/auth/me").header("Authorization", oldAccess))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/v1/platform/tenants/{id}/admins/{adminId}/password", UUID.randomUUID(), tenantAdmin.getId())
                        .header("Authorization", bearer(platformAdmin)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"novaSenha123456\"}"))
                .andExpect(status().isNotFound());
    }

    private String bearer(User user) { return "Bearer " + tokens.createAccessToken(user); }
}
