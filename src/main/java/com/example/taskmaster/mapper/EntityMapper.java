package com.example.taskmaster.mapper;

import com.example.taskmaster.dto.*;
import com.example.taskmaster.entity.*;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/**
 * Converts entities to DTOs.
 *
 * Why a separate mapper?
 *   - Single Responsibility: controllers and services shouldn't know how to map
 *   - Reusability: the same mapping logic is used across multiple services
 *   - In larger projects, you'd use MapStruct (generates mappers at compile time)
 *     but manual mapping is clearer for learning
 */
@Component
public class EntityMapper {

    public UserDto toUserDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .bio(user.getBio())
                .createdAt(user.getCreatedAt())
                .build();
    }

    public TaskDto toTaskDto(Task task) {
        return TaskDto.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus())
                .priority(task.getPriority())
                .dueDate(task.getDueDate())
                .creator(toUserDto(task.getCreator()))
                .assignee(task.getAssignee() != null ? toUserDto(task.getAssignee()) : null)
                .teamId(task.getTeam().getId())
                .teamName(task.getTeam().getName())
                .commentCount(task.getComments().size())
                .attachmentCount(task.getAttachments().size())
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }

    public TeamDto toTeamDto(Team team) {
        return TeamDto.builder()
                .id(team.getId())
                .name(team.getName())
                .description(team.getDescription())
                .createdAt(team.getCreatedAt())
                .members(team.getMemberships().stream()
                        .map(m -> TeamDto.MemberDto.builder()
                                .userId(m.getUser().getId())
                                .fullName(m.getUser().getFullName())
                                .email(m.getUser().getEmail())
                                .role(m.getRole())
                                .joinedAt(m.getJoinedAt())
                                .build())
                        .collect(Collectors.toList()))
                .build();
    }

    public CommentDto toCommentDto(Comment comment) {
        return CommentDto.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .author(toUserDto(comment.getAuthor()))
                .createdAt(comment.getCreatedAt())
                .build();
    }

    public AttachmentDto toAttachmentDto(Attachment attachment) {
        return AttachmentDto.builder()
                .id(attachment.getId())
                .fileName(attachment.getFileName())
                .contentType(attachment.getContentType())
                .fileSize(attachment.getFileSize())
                .downloadUrl("/api/tasks/" + attachment.getTask().getId()
                        + "/attachments/" + attachment.getId() + "/download")
                .uploadedBy(toUserDto(attachment.getUploadedBy()))
                .uploadedAt(attachment.getUploadedAt())
                .build();
    }
}
