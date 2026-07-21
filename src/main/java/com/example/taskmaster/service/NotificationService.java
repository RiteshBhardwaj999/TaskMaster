package com.example.taskmaster.service;

import com.example.taskmaster.dto.NotificationDto;
import com.example.taskmaster.entity.Comment;
import com.example.taskmaster.entity.Task;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Sends real-time notifications via WebSocket.
 *
 * SimpMessagingTemplate is Spring's tool for sending STOMP messages.
 * convertAndSend(destination, payload) serializes the payload to JSON
 * and sends it to all clients subscribed to that destination.
 *
 * Notification flow:
 *   1. TaskService creates/updates a task
 *   2. TaskService calls notificationService.notifyTaskAssigned(task)
 *   3. This service sends a message to /topic/user/{assigneeId}/notifications
 *   4. The assignee's browser (subscribed to that topic) receives the notification instantly
 *
 * Each user subscribes to their personal notification channel:
 *   /topic/user/{userId}/notifications
 * This ensures users only receive notifications meant for them.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Notify a user that a task has been assigned to them.
     */
    public void notifyTaskAssigned(Task task) {
        if (task.getAssignee() == null) return;

        NotificationDto notification = NotificationDto.builder()
                .type("TASK_ASSIGNED")
                .message("You have been assigned to task: " + task.getTitle())
                .taskId(task.getId())
                .teamId(task.getTeam().getId())
                .timestamp(LocalDateTime.now())
                .build();

        // Send to the assignee's personal notification channel
        messagingTemplate.convertAndSend(
                "/topic/user/" + task.getAssignee().getId() + "/notifications",
                notification);
    }

    /**
     * Notify team members that a task was updated.
     */
    public void notifyTaskUpdated(Task task) {
        NotificationDto notification = NotificationDto.builder()
                .type("TASK_UPDATED")
                .message("Task updated: " + task.getTitle())
                .taskId(task.getId())
                .teamId(task.getTeam().getId())
                .timestamp(LocalDateTime.now())
                .build();

        // Send to the team's channel — all team members will receive it
        messagingTemplate.convertAndSend(
                "/topic/team/" + task.getTeam().getId() + "/notifications",
                notification);
    }

    /**
     * Notify when a comment is added to a task.
     */
    public void notifyCommentAdded(Task task, Comment comment) {
        NotificationDto notification = NotificationDto.builder()
                .type("COMMENT_ADDED")
                .message(comment.getAuthor().getFullName() + " commented on: " + task.getTitle())
                .taskId(task.getId())
                .teamId(task.getTeam().getId())
                .timestamp(LocalDateTime.now())
                .build();

        messagingTemplate.convertAndSend(
                "/topic/team/" + task.getTeam().getId() + "/notifications",
                notification);

        // Also notify the task assignee specifically
        if (task.getAssignee() != null
                && !task.getAssignee().getId().equals(comment.getAuthor().getId())) {
            messagingTemplate.convertAndSend(
                    "/topic/user/" + task.getAssignee().getId() + "/notifications",
                    notification);
        }
    }
}
