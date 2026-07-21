package com.example.taskmaster.controller;

import com.example.taskmaster.dto.ApiResponse;
import com.example.taskmaster.dto.AttachmentDto;
import com.example.taskmaster.entity.Attachment;
import com.example.taskmaster.security.CustomUserDetails;
import com.example.taskmaster.service.AttachmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Attachment REST controller — handles file uploads and downloads.
 *
 * Upload uses @RequestParam("file") MultipartFile — Spring parses multipart/form-data
 * requests and provides the uploaded file as a MultipartFile object.
 *
 * Download returns a Resource with Content-Disposition header set to "attachment"
 * so the browser downloads the file instead of displaying it.
 */
@RestController
@RequestMapping("/api/tasks/{taskId}/attachments")
@RequiredArgsConstructor
public class AttachmentController {

    private final AttachmentService attachmentService;

    @PostMapping
    public ResponseEntity<ApiResponse<AttachmentDto>> uploadAttachment(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long taskId,
            @RequestParam("file") MultipartFile file) {
        AttachmentDto attachment = attachmentService.uploadAttachment(
                currentUser.getId(), taskId, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "File uploaded successfully", attachment));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AttachmentDto>>> getAttachments(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long taskId) {
        List<AttachmentDto> attachments = attachmentService.getAttachments(
                currentUser.getId(), taskId);
        return ResponseEntity.ok(new ApiResponse<>(true, "Attachments retrieved", attachments));
    }

    /**
     * Download a file. Sets headers so browser triggers a file download.
     * Content-Disposition: attachment; filename="report.pdf" tells the browser
     * to save the file with the original name.
     */
    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<Resource> downloadAttachment(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long taskId,
            @PathVariable Long attachmentId) {
        Resource resource = attachmentService.downloadAttachment(
                currentUser.getId(), attachmentId);
        Attachment attachment = attachmentService.getAttachmentEntity(attachmentId);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        attachment.getContentType() != null
                                ? attachment.getContentType()
                                : "application/octet-stream"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + attachment.getFileName() + "\"")
                .body(resource);
    }

    @DeleteMapping("/{attachmentId}")
    public ResponseEntity<ApiResponse<Void>> deleteAttachment(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long taskId,
            @PathVariable Long attachmentId) {
        attachmentService.deleteAttachment(currentUser.getId(), attachmentId);
        return ResponseEntity.ok(new ApiResponse<>(true, "Attachment deleted"));
    }
}
