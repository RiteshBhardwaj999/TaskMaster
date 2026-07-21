package com.example.taskmaster.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

/**
 * Handles JWT token creation and validation.
 *
 * How JWT tokens work:
 *   A JWT has 3 parts separated by dots: HEADER.PAYLOAD.SIGNATURE
 *   - Header: algorithm used (HS256)
 *   - Payload: claims — data stored in the token (user email, expiration time)
 *   - Signature: HMAC-SHA256(header + payload, secret_key)
 *
 * The server signs the token with a secret key. If anyone tampers with the payload,
 * the signature won't match, and validation fails. This is how stateless auth works —
 * the token itself proves the user's identity without querying a session store.
 */
@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final long jwtExpirationMs;

    // Set to store invalidated tokens (for logout). In production, use Redis.
    private final Set<String> blacklistedTokens = new HashSet<>();

    /**
     * @Value injects values from application.properties.
     * Spring reads "app.jwt.secret" and passes it to this constructor.
     */
    public JwtTokenProvider(
            @Value("${app.jwt.secret}") String jwtSecret,
            @Value("${app.jwt.expiration-ms}") long jwtExpirationMs) {
        this.key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        this.jwtExpirationMs = jwtExpirationMs;
    }

    /**
     * Generate a JWT token after successful authentication.
     * The "subject" is the user's email — this is what we extract later to identify them.
     */
    public String generateToken(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpirationMs);

        return Jwts.builder()
                .subject(userDetails.getUsername())           // email
                .claim("userId", userDetails.getId())         // custom claim
                .claim("fullName", userDetails.getFullName()) // custom claim
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(key)
                .compact();
    }

    // Extract email from token
    public String getEmailFromToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    // Validate token: checks signature, expiration, and blacklist
    public boolean validateToken(String token) {
        try {
            if (blacklistedTokens.contains(token)) {
                return false;
            }
            Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    // Add token to blacklist (for logout)
    public void blacklistToken(String token) {
        blacklistedTokens.add(token);
    }
}
