package com.example.taskmaster.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Central security configuration.
 *
 * Key concepts:
 *
 * 1. @Configuration — Marks this class as a Spring configuration (replaces XML config).
 *    Methods annotated with @Bean return objects that Spring manages.
 *
 * 2. SessionCreationPolicy.STATELESS — No HTTP sessions. Every request must carry a JWT token.
 *    This is essential for REST APIs — sessions are for server-rendered web apps.
 *
 * 3. BCryptPasswordEncoder — Hashes passwords with a salt. BCrypt is deliberately slow,
 *    making brute-force attacks impractical. Never store plain-text passwords.
 *
 * 4. Filter chain order: Our JwtAuthenticationFilter runs BEFORE Spring's default
 *    UsernamePasswordAuthenticationFilter. This way, JWT auth is checked first.
 *
 * 5. CSRF is disabled because we use JWT (stateless). CSRF protection is for
 *    cookie-based auth where the browser auto-sends credentials.
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Disable CSRF — not needed for stateless JWT auth
            .csrf(csrf -> csrf.disable())

            // Return 401 JSON response for unauthenticated requests
            .exceptionHandling(ex -> ex.authenticationEntryPoint(jwtAuthenticationEntryPoint))

            // No sessions — every request is independently authenticated via JWT
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // Define which endpoints are public vs protected
            .authorizeHttpRequests(auth -> auth
                // Public endpoints — no token needed
                .requestMatchers("/api/auth/register", "/api/auth/login").permitAll()
                // WebSocket endpoint must be accessible
                .requestMatchers("/ws/**").permitAll()
                // Swagger UI + generated OpenAPI spec — public so the API is browsable without a token first
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                // Everything else requires authentication
                .anyRequest().authenticated()
            );

        // Add our JWT filter before Spring's default authentication filter
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }
}
