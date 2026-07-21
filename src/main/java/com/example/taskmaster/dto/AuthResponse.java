package com.example.taskmaster.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private String type;
    private Long userId;
    private String email;
    private String fullName;

    public AuthResponse(String token, Long userId, String email, String fullName) {
        this.token = token;
        this.type = "Bearer";  // Standard JWT token type
        this.userId = userId;
        this.email = email;
        this.fullName = fullName;
    }
}
