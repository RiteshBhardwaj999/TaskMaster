package com.example.taskmaster.controller;

import com.example.taskmaster.dto.ApiResponse;
import com.example.taskmaster.dto.CommentDto;
import com.example.taskmaster.dto.CommentRequest;
import com.example.taskmaster.security.CustomUserDetails;
import com.example.taskmaster.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Comment REST controller — nested under tasks.
 *
 * URL pattern: /api/tasks/{taskId}/comments
 * This nesting makes it clear that comments belong to tasks.
 */
@RestController
@RequestMapping("/api/tasks/{taskId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    public ResponseEntity<ApiResponse<CommentDto>> addComment(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long taskId,
            @Valid @RequestBody CommentRequest request) {
        CommentDto comment = commentService.addComment(currentUser.getId(), taskId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Comment added", comment));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<CommentDto>>> getComments(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long taskId,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<CommentDto> comments = commentService.getComments(currentUser.getId(), taskId, pageable);
        return ResponseEntity.ok(new ApiResponse<>(true, "Comments retrieved", comments));
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<ApiResponse<Void>> deleteComment(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long taskId,
            @PathVariable Long commentId) {
        commentService.deleteComment(currentUser.getId(), commentId);
        return ResponseEntity.ok(new ApiResponse<>(true, "Comment deleted"));
    }
}
