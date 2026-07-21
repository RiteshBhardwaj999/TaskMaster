package com.example.taskmaster.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AttachmentDto {
    private Long id;
    private String fileName;
    private String contentType;
    private Long fileSize;
    private String downloadUrl;
    private UserDto uploadedBy;
    private LocalDateTime uploadedAt;
}
