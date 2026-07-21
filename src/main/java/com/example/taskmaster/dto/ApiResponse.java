package com.example.taskmaster.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * Generic API response wrapper.
 * Provides a consistent response structure across all endpoints.
 *
 * Usage: return new ApiResponse<>(true, "Task created", taskDto);
 */
@Data
@AllArgsConstructor
public class ApiResponse<T> {
    private boolean success;
    private String message;
    private T data;

    // Convenience constructors for common patterns
    public ApiResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
        this.data = null;
    }
}
