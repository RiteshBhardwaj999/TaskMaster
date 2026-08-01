package com.example.taskmaster.integration;

import com.example.taskmaster.dto.AuthRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end test that exercises the real Spring context: HTTP layer, Spring
 * Security's JWT filter chain, the service layer, and JPA persistence — all
 * wired together exactly as they would be in production, minus the network hop
 * (MockMvc dispatches requests in-process, so there's no real port involved).
 *
 * This complements the fast, mocked-out unit tests in AuthServiceTest by proving
 * the pieces actually fit together: that a token minted by /login is genuinely
 * accepted by the JwtAuthenticationFilter on a protected endpoint, for example.
 *
 * MockMvc is built manually from the WebApplicationContext (rather than via
 * @AutoConfigureMockMvc) because Spring Boot 4.1's test-autoconfigure module
 * doesn't yet ship a servlet/MockMvc auto-configuration package — this
 * webAppContextSetup + springSecurity() combination is the underlying
 * mechanism @AutoConfigureMockMvc itself uses, so behavior is identical.
 *
 * @ActiveProfiles("test") switches the datasource to the in-memory H2 database
 * defined in src/test/resources/application-test.properties, so this test never
 * touches the real PostgreSQL instance.
 */
@SpringBootTest
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    // Built directly rather than @Autowired: Spring Boot 4.1 registers Jackson 3.x's
    // tools.jackson.databind.ObjectMapper as the managed bean, but com.fasterxml.jackson.databind
    // (the classic Jackson 2.x package) is only on our classpath transitively via jjwt-jackson —
    // there's no Spring bean of that specific type to inject. A plain `new ObjectMapper()` is
    // exactly what these tests need: serializing simple request DTOs to JSON strings.
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUpMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void fullAuthFlow_registerThenLoginThenAccessProfile() throws Exception {
        AuthRequest.Register registerRequest = new AuthRequest.Register();
        registerRequest.setFullName("Integration Test User");
        registerRequest.setEmail("integration.test@example.com");
        registerRequest.setPassword("password123");

        // 1. Register — should create the user and return a usable JWT
        String registerResponseJson = mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.email").value("integration.test@example.com"))
                .andReturn().getResponse().getContentAsString();

        String tokenFromRegister = objectMapper.readTree(registerResponseJson)
                .path("data").path("token").asText();

        // 2. Login with the same credentials — should independently mint a valid token
        AuthRequest.Login loginRequest = new AuthRequest.Login();
        loginRequest.setEmail("integration.test@example.com");
        loginRequest.setPassword("password123");

        String loginResponseJson = mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        String tokenFromLogin = objectMapper.readTree(loginResponseJson)
                .path("data").path("token").asText();

        // 3. Access a protected endpoint using the login token — proves the JwtAuthenticationFilter,
        //    JwtTokenProvider, and SecurityConfig are correctly wired end-to-end
        mockMvc.perform(get("/api/auth/profile")
                        .header("Authorization", "Bearer " + tokenFromLogin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("integration.test@example.com"))
                .andExpect(jsonPath("$.data.fullName").value("Integration Test User"));

        // Sanity check: register's own token should also be already valid (auto-login on register)
        mockMvc.perform(get("/api/auth/profile")
                        .header("Authorization", "Bearer " + tokenFromRegister))
                .andExpect(status().isOk());
    }

    @Test
    void register_withDuplicateEmail_returnsBadRequest() throws Exception {
        AuthRequest.Register registerRequest = new AuthRequest.Register();
        registerRequest.setFullName("First User");
        registerRequest.setEmail("duplicate@example.com");
        registerRequest.setPassword("password123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        // Registering the same email again must be rejected, not silently overwrite the user
        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void accessProtectedEndpoint_withoutToken_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/auth/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void register_withInvalidEmail_returnsValidationError() throws Exception {
        AuthRequest.Register registerRequest = new AuthRequest.Register();
        registerRequest.setFullName("Bad Email User");
        registerRequest.setEmail("not-an-email");
        registerRequest.setPassword("password123");

        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.email").exists());
    }
}
