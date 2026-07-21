package com.example.taskmaster.enums;

/**
 * Roles within a team. OWNER can manage members and delete the team.
 * ADMIN can manage tasks. MEMBER can only work on assigned tasks.
 */
public enum TeamRole {
    OWNER,
    ADMIN,
    MEMBER
}
