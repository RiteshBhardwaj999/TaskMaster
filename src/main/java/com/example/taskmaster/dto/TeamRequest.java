package com.example.taskmaster.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

public class TeamRequest {

    @Data
    public static class Create {
        @NotBlank(message = "Team name is required")
        @Size(max = 200, message = "Team name must be under 200 characters")
        private String name;

        @Size(max = 1000, message = "Description must be under 1000 characters")
        private String description;
    }

    @Data
    public static class AddMember {
        @NotBlank(message = "Email is required")
        private String email;  // Add member by email
    }
}
