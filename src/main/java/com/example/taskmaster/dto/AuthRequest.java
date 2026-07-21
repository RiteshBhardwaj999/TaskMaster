package com.example.taskmaster.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * DTOs for authentication requests.
 * @NotBlank ensures the field is not null, not empty, and not just whitespace.
 * @Size enforces length constraints — important for security (prevents absurdly long passwords).
 */
public class AuthRequest {

    @Data  // Lombok: generates getters, setters, toString, equals, hashCode
    public static class Register {
        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Name must be under 100 characters")
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be 6-100 characters")
        private String password;
    }

    @Data
    public static class Login {
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        @NotBlank(message = "Password is required")
        private String password;
    }

    @Data
    public static class UpdateProfile {
        @Size(max = 100, message = "Name must be under 100 characters")
        private String fullName;

        @Size(max = 500, message = "Bio must be under 500 characters")
        private String bio;
    }
}
