package com.example.taskmaster.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Called when an unauthenticated user tries to access a protected endpoint.
 *
 * Without this, Spring Security would redirect to a login page (designed for web apps).
 * For a REST API, we want to return a JSON error response with HTTP 401 instead.
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        // Write JSON response manually to avoid Jackson version issues
        String jsonResponse = "{\"success\":false,\"message\":\"Authentication required. Please login.\",\"data\":null}";
        response.getOutputStream().write(jsonResponse.getBytes());
    }
}
