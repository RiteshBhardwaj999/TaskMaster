package com.example.taskmaster.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT Authentication Filter — runs BEFORE every request reaches a controller.
 *
 * How the filter chain works in Spring Security:
 *   HTTP Request → [Filter1] → [Filter2] → ... → [JwtAuthFilter] → ... → Controller
 *
 * This filter:
 *   1. Checks if the request has an "Authorization: Bearer <token>" header
 *   2. If yes, extracts and validates the token
 *   3. If valid, loads the user and sets them as "authenticated" in SecurityContext
 *   4. The controller can then access the authenticated user
 *
 * OncePerRequestFilter ensures this runs exactly once per request
 * (important because filters can accidentally run multiple times with forwards/includes).
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // Step 1: Extract JWT from the Authorization header
        String jwt = getJwtFromRequest(request);

        // Step 2: Validate token and set authentication
        if (StringUtils.hasText(jwt) && tokenProvider.validateToken(jwt)) {
            String email = tokenProvider.getEmailFromToken(jwt);

            // Step 3: Load user details from DB
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);

            // Step 4: Create authentication token and set it in SecurityContext
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        // Step 5: Continue the filter chain (pass to next filter or controller)
        filterChain.doFilter(request, response);
    }

    /**
     * Extract token from "Authorization: Bearer eyJhbGciOi..." header.
     * The "Bearer " prefix (7 chars) is part of the OAuth2 standard.
     */
    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
