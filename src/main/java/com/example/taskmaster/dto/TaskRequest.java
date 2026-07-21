package com.example.taskmaster.dto;

import com.example.taskmaster.enums.TaskPriority;
import com.example.taskmaster.enums.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

public class TaskRequest {

    @Data
    public static class Create {
        @NotBlank(message = "Title is required")
        @Size(max = 300, message = "Title must be under 300 characters")
        private String title;

        private String description;

        private LocalDate dueDate;

        private TaskPriority priority;  // Defaults to MEDIUM if null

        private Long assigneeId;  // Optional — can create unassigned tasks

        @NotNull(message = "Team ID is required")
        private Long teamId;
    }

    @Data
    public static class Update {
        @Size(max = 300, message = "Title must be under 300 characters")
        private String title;

        private String description;

        private LocalDate dueDate;

        private TaskStatus status;

        private TaskPriority priority;

        private Long assigneeId;
    }
}
