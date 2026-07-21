package com.example.taskmaster.enums;

/**
 * Represents the lifecycle states of a task.
 * Stored as STRING in DB so reordering won't break existing data.
 */
public enum TaskStatus {
    OPEN,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}
