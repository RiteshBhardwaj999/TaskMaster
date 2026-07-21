package com.example.taskmaster.service;

import com.example.taskmaster.dto.AttachmentDto;
import com.example.taskmaster.entity.Attachment;
import com.example.taskmaster.entity.Task;
import com.example.taskmaster.entity.User;
import com.example.taskmaster.exception.BadRequestException;
import com.example.taskmaster.exception.ResourceNotFoundException;
import com.example.taskmaster.exception.UnauthorizedException;
import com.example.taskmaster.mapper.EntityMapper;
import com.example.taskmaster.repository.AttachmentRepository;
import com.example.taskmaster.repository.TaskRepository;
import com.example.taskmaster.repository.TeamMembershipRepository;
import com.example.taskmaster.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Handles file uploads and downloads for task attachments.
 *
 * File storage strategy:
 *   - Files are stored on the local filesystem (configurable via app.upload.dir)
 *   - Each file gets a UUID-based name to prevent collisions and path traversal attacks
 *   - Original file name is preserved in the database for display
 *   - In production, you'd replace this with S3, GCS, or Azure Blob Storage
 *
 * MultipartFile:
 *   Spring's abstraction for uploaded files. It provides:
 *   - getOriginalFilename() — the name on the user's machine
 *   - getContentType() — MIME type (image/png, application/pdf, etc.)
 *   - getSize() — file size in bytes
 *   - getInputStream() — the file content for saving
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AttachmentService {

    private final AttachmentRepository attachmentRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TeamMembershipRepository membershipRepository;
    private final EntityMapper mapper;

    @Value("${app.upload.dir}")
    private String uploadDir;

    /**
     * Upload a file and attach it to a task.
     */
    public AttachmentDto uploadAttachment(Long userId, Long taskId, MultipartFile file) {
        if (file.isEmpty()) {
            throw new BadRequestException("File is empty");
        }

        User uploader = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
        validateTeamMembership(userId, task.getTeam().getId());

        try {
            // Create upload directory if it doesn't exist
            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            // Generate unique filename to prevent collisions
            String storedFileName = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Path targetPath = uploadPath.resolve(storedFileName);

            // Copy file to target location
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            // Save metadata to database
            Attachment attachment = Attachment.builder()
                    .fileName(file.getOriginalFilename())
                    .storedFileName(storedFileName)
                    .filePath(targetPath.toString())
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .task(task)
                    .uploadedBy(uploader)
                    .build();

            attachment = attachmentRepository.save(attachment);
            return mapper.toAttachmentDto(attachment);

        } catch (IOException e) {
            throw new BadRequestException("Failed to upload file: " + e.getMessage());
        }
    }

    /**
     * Download an attachment file.
     * Returns a Resource that Spring can stream to the client.
     */
    @Transactional(readOnly = true)
    public Resource downloadAttachment(Long userId, Long attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment", "id", attachmentId));
        validateTeamMembership(userId, attachment.getTask().getTeam().getId());

        try {
            Path filePath = Paths.get(attachment.getFilePath()).normalize();
            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists()) {
                return resource;
            } else {
                throw new ResourceNotFoundException("File not found on disk");
            }
        } catch (MalformedURLException e) {
            throw new BadRequestException("Invalid file path");
        }
    }

    /**
     * Get attachment metadata (not the file itself).
     */
    @Transactional(readOnly = true)
    public Attachment getAttachmentEntity(Long attachmentId) {
        return attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment", "id", attachmentId));
    }

    /**
     * List all attachments for a task.
     */
    @Transactional(readOnly = true)
    public List<AttachmentDto> getAttachments(Long userId, Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
        validateTeamMembership(userId, task.getTeam().getId());

        return attachmentRepository.findByTaskId(taskId).stream()
                .map(mapper::toAttachmentDto)
                .collect(Collectors.toList());
    }

    /**
     * Delete an attachment. Only the uploader can delete.
     */
    public void deleteAttachment(Long userId, Long attachmentId) {
        Attachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment", "id", attachmentId));

        if (!attachment.getUploadedBy().getId().equals(userId)) {
            throw new UnauthorizedException("You can only delete your own attachments");
        }

        // Delete file from filesystem
        try {
            Files.deleteIfExists(Paths.get(attachment.getFilePath()));
        } catch (IOException e) {
            // Log but don't fail — DB record is the source of truth
        }

        attachmentRepository.delete(attachment);
    }

    private void validateTeamMembership(Long userId, Long teamId) {
        if (!membershipRepository.existsByUserIdAndTeamId(userId, teamId)) {
            throw new UnauthorizedException("You are not a member of this team");
        }
    }
}
