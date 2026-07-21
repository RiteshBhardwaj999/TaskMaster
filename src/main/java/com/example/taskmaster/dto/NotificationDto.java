package com.example.taskmaster.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Sent over WebSocket to notify users in real-time.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDto {
    private String type;      // e.g., "TASK_ASSIGNED", "TASK_UPDATED", "COMMENT_ADDED"
    private String message;
    private Long taskId;
    private Long teamId;
    private LocalDateTime timestamp;
}
