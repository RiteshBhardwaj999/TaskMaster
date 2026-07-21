package com.example.taskmaster.dto;

import com.example.taskmaster.enums.TaskPriority;
import com.example.taskmaster.enums.TaskStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class TaskDto {
    private Long id;
    private String title;
    private String description;
    private TaskStatus status;
    private TaskPriority priority;
    private LocalDate dueDate;
    private UserDto creator;
    private UserDto assignee;    // Can be null
    private Long teamId;
    private String teamName;
    private int commentCount;
    private int attachmentCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
