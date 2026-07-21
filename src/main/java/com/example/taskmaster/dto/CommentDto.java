package com.example.taskmaster.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class CommentDto {
    private Long id;
    private String content;
    private UserDto author;
    private LocalDateTime createdAt;
}
