package com.goup.comandas;

import com.goup.comandas.auth.repository.RefreshTokenRepository;
import com.goup.comandas.tenant.entity.Tenant;
import com.goup.comandas.tenant.repository.TenantRepository;
import com.goup.comandas.user.entity.User;
import com.goup.comandas.user.entity.UserRole;
import com.goup.comandas.user.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "app.jwt.secret=test_secret_with_at_least_32_characters_123456",
        "app.jwt.access-expiration=15m",
        "app.jwt.refresh-expiration=7d",
        "app.auth.rate-limit-attempts=5",
        "app.auth.api-rate-limit-requests=15"
})
class AuthFlowIntegrationTests {

    private static final String EMAIL = "admin@goup.local";
    private static final String PASSWORD = "senha-segura";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("postgres:17-alpine")
    )
            .withDatabaseName("goup_comandas_test")
            .withUsername("goup_test")
            .withPassword("goup_test");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    TenantRepository tenantRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    RefreshTokenRepository refreshTokenRepository;

    @BeforeEach
    void setUp() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
        tenantRepository.deleteAll();

        Tenant tenant = tenantRepository.save(Tenant.create("GoUp Lanches Teste", "goup-teste"));
        userRepository.save(User.create(
                tenant,
                "Administrador",
                EMAIL,
                passwordEncoder.encode(PASSWORD),
                UserRole.ADMIN
        ));
    }

    @Test
    void completesLoginMeRefreshAndLogoutFlow() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .with(remoteAddress("10.0.0.1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.user.email").value(EMAIL))
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("HttpOnly")))
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(login.getResponse().getContentAsString());
        String accessToken = loginJson.get("accessToken").stringValue();
        Cookie firstRefreshCookie = login.getResponse().getCookie("goup_refresh_token");
        assertThat(firstRefreshCookie).isNotNull();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Administrador"))
                .andExpect(jsonPath("$.email").value(EMAIL));

        MvcResult refresh = mockMvc.perform(post("/api/v1/auth/refresh")
                        .with(remoteAddress("10.0.0.1"))
                        .cookie(firstRefreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andReturn();

        Cookie rotatedRefreshCookie = refresh.getResponse().getCookie("goup_refresh_token");
        assertThat(rotatedRefreshCookie).isNotNull();
        assertThat(rotatedRefreshCookie.getValue()).isNotEqualTo(firstRefreshCookie.getValue());

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(firstRefreshCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_REFRESH_TOKEN"));

        mockMvc.perform(post("/api/v1/auth/logout").cookie(rotatedRefreshCookie))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Max-Age=0")));

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(rotatedRefreshCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsInvalidCredentialsWithoutLeakingUserData() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(remoteAddress("10.0.0.2"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("senha-errada")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos."));

        User user = userRepository.findAllByEmailIgnoreCase(EMAIL).getFirst();
        assertThat(user.getFailedLoginAttempts()).isEqualTo(1);
    }

    @Test
    void temporarilyLocksUserAfterFiveInvalidPasswords() throws Exception {
        for (int attempt = 1; attempt <= 4; attempt++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .with(remoteAddress("10.0.0.3"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginBody("senha-errada")))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(remoteAddress("10.0.0.3"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("senha-errada")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"));

        User user = userRepository.findAllByEmailIgnoreCase(EMAIL).getFirst();
        assertThat(user.getLockedUntil()).isNotNull();

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(remoteAddress("10.0.0.30"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"));
    }

    @Test
    void protectsAuthenticatedEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
    }

    @Test
    void limitsLoginAttemptsByClientAddress() throws Exception {
        String unknownUserBody = """
                {
                  "email": "inexistente@goup.local",
                  "password": "senha-errada"
                }
                """;

        for (int attempt = 1; attempt <= 5; attempt++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .with(remoteAddress("10.0.0.4"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(unknownUserBody))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(remoteAddress("10.0.0.4"))
                        .header("X-Real-IP", "203.0.113.6")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unknownUserBody))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("AUTH_RATE_LIMITED"));
    }

    @Test
    void rejectsOversizedLoginFields() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(remoteAddress("10.0.0.5"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("x".repeat(73))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void limitsAuthenticatedApiRequestsPerUser() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .with(remoteAddress("10.0.0.6"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(login.getResponse().getContentAsString()).get("accessToken").stringValue();

        for (int attempt = 0; attempt < 15; attempt++) {
            mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("API_RATE_LIMITED"));
    }

    private String loginBody(String password) {
        return """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(EMAIL, password);
    }

    private RequestPostProcessor remoteAddress(String address) {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }
}
