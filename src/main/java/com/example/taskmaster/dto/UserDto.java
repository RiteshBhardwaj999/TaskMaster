package com.example.taskmaster.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * User data returned in API responses.
 * Notice: NO password field. This is the whole point of DTOs.
 */
@Data
@Builder
public class UserDto {
    private Long id;
    private String fullName;
    private String email;
    private String bio;
    private LocalDateTime createdAt;
}
