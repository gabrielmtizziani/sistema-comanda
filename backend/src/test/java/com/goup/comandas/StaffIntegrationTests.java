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
class StaffIntegrationTests {
    @Container @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JwtTokenService tokens;
    @Autowired TenantRepository tenants;
    @Autowired UserRepository users;
    @Autowired RefreshTokenRepository refreshTokens;
    @Autowired JdbcTemplate jdbc;

    private User admin;
    private User attendant;
    private User otherAdmin;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM audit_logs"); refreshTokens.deleteAll(); users.deleteAll(); tenants.deleteAll();
        Tenant first = tenants.save(Tenant.create("Primeiro", "primeiro"));
        Tenant second = tenants.save(Tenant.create("Segundo", "segundo"));
        admin = users.save(User.create(first, "Admin", "admin@primeiro.local", "hash", UserRole.ADMIN));
        attendant = users.save(User.create(first, "Atendente", "atendente@primeiro.local", "hash", UserRole.ATTENDANT));
        otherAdmin = users.save(User.create(second, "Outro", "admin@segundo.local", "hash", UserRole.ADMIN));
    }

    @Test
    void createsListsAndRestrictsStaffByTenantAndRole() throws Exception {
        String result = mvc.perform(post("/api/v1/users").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Novo", "novo@primeiro.local", "ATTENDANT", "12345678")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        UUID id = UUID.fromString(mapper.readTree(result).get("id").stringValue());
        assertThat(users.findById(id).orElseThrow().getPasswordHash()).startsWith("$2");
        mvc.perform(get("/api/v1/users").header("Authorization", bearer(admin)).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content.length()").value(1));
        mvc.perform(get("/api/v1/users/{id}", id).header("Authorization", bearer(otherAdmin)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/users").header("Authorization", bearer(attendant)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/users").header("Authorization", bearer(otherAdmin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/v1/users").header("Authorization", bearer(admin)).param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void protectsAdminAndInvalidatesDeactivatedAccess() throws Exception {
        mvc.perform(patch("/api/v1/users/{id}/status", admin.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SELF_ADMIN_CHANGE"));
        mvc.perform(put("/api/v1/users/{id}", admin.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Admin", admin.getEmail(), "ATTENDANT", "")))
                .andExpect(status().isConflict());
        String oldToken = bearer(attendant);
        mvc.perform(patch("/api/v1/users/{id}/status", attendant.getId()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mvc.perform(get("/api/v1/auth/me").header("Authorization", oldToken))
                .andExpect(status().isUnauthorized());
    }

    private String body(String name, String email, String role, String password) {
        return "{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"role\":\"" + role
                + "\",\"active\":true" + (password.isEmpty() ? "" : ",\"password\":\"" + password + "\"") + "}";
    }
    private String bearer(User user) { return "Bearer " + tokens.createAccessToken(user); }
}
