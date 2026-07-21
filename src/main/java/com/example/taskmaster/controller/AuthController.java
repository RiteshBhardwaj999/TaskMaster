package com.example.taskmaster.controller;

import com.example.taskmaster.dto.*;
import com.example.taskmaster.security.CustomUserDetails;
import com.example.taskmaster.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Authentication REST controller.
 *
 * Key annotations explained:
 *
 * @RestController — Combines @Controller + @ResponseBody
 *   Every method return value is automatically serialized to JSON.
 *
 * @RequestMapping("/api/auth") — Base URL path for all endpoints in this controller.
 *   All methods here will have URLs starting with /api/auth/...
 *
 * @PostMapping("/register") — Maps HTTP POST requests to /api/auth/register
 *
 * @Valid — Triggers bean validation on the request body. If validation fails,
 *   Spring throws MethodArgumentNotValidException, caught by GlobalExceptionHandler.
 *
 * @RequestBody — Deserializes the JSON request body into the Java object.
 *   Spring uses Jackson to convert {"email": "..."} → AuthRequest.Login object.
 *
 * @AuthenticationPrincipal — Injects the currently authenticated user.
 *   Spring extracts this from the SecurityContext (set by JwtAuthenticationFilter).
 *
 * ResponseEntity — Gives full control over the HTTP response: status code, headers, body.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/auth/register
     * Creates a new user account and returns a JWT token.
     *
     * Returns HTTP 201 (Created) on success — the standard code for resource creation.
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody AuthRequest.Register request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "User registered successfully", response));
    }

    /**
     * POST /api/auth/login
     * Authenticates user and returns a JWT token.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody AuthRequest.Login request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(new ApiResponse<>(true, "Login successful", response));
    }

    /**
     * GET /api/auth/profile
     * Returns the authenticated user's profile.
     *
     * This endpoint is protected — JwtAuthenticationFilter validates the token
     * and sets the CustomUserDetails in SecurityContext before we get here.
     */
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UserDto>> getProfile(
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        UserDto profile = authService.getProfile(currentUser.getId());
        return ResponseEntity.ok(new ApiResponse<>(true, "Profile retrieved", profile));
    }

    /**
     * PUT /api/auth/profile
     * Updates the authenticated user's profile (partial update).
     */
    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<UserDto>> updateProfile(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @Valid @RequestBody AuthRequest.UpdateProfile request) {
        UserDto profile = authService.updateProfile(currentUser.getId(), request);
        return ResponseEntity.ok(new ApiResponse<>(true, "Profile updated", profile));
    }

    /**
     * POST /api/auth/logout
     * Blacklists the current JWT token.
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader("Authorization") String bearerToken) {
        String token = bearerToken.substring(7);  // Remove "Bearer " prefix
        authService.logout(token);
        return ResponseEntity.ok(new ApiResponse<>(true, "Logged out successfully"));
    }
}
