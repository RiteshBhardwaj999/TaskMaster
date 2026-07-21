package com.example.taskmaster.controller;

import com.example.taskmaster.dto.ApiResponse;
import com.example.taskmaster.dto.TaskDto;
import com.example.taskmaster.dto.TaskRequest;
import com.example.taskmaster.enums.TaskStatus;
import com.example.taskmaster.security.CustomUserDetails;
import com.example.taskmaster.service.TaskService;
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
 * Task management REST controller.
 *
 * RESTful URL conventions:
 *   POST   /api/tasks          → Create a task
 *   GET    /api/tasks/{id}     → Get a single task
 *   PUT    /api/tasks/{id}     → Update a task
 *   DELETE /api/tasks/{id}     → Delete a task
 *   GET    /api/tasks/my       → Get tasks assigned to me
 *   GET    /api/tasks/team/{id} → Get tasks by team
 *   GET    /api/tasks/search   → Search tasks
 *
 * @PageableDefault — Sets default pagination: 10 items per page, sorted by createdAt descending.
 *   The client can override with: ?page=0&size=20&sort=dueDate,asc
 *
 * @PathVariable — Extracts values from the URL path. In /api/tasks/{id}, {id} is a path variable.
 * @RequestParam — Extracts values from query parameters. In /api/tasks?status=OPEN, status is a param.
 */
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    public ResponseEntity<ApiResponse<TaskDto>> createTask(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @Valid @RequestBody TaskRequest.Create request) {
        TaskDto task = taskService.createTask(currentUser.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Task created successfully", task));
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<ApiResponse<TaskDto>> getTask(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long taskId) {
        TaskDto task = taskService.getTask(currentUser.getId(), taskId);
        return ResponseEntity.ok(new ApiResponse<>(true, "Task retrieved", task));
    }

    /**
     * Get tasks assigned to the authenticated user.
     * Supports optional status filter: GET /api/tasks/my?status=OPEN
     */
    @GetMapping("/my")
    public ResponseEntity<ApiResponse<Page<TaskDto>>> getMyTasks(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestParam(required = false) TaskStatus status,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        Page<TaskDto> tasks = taskService.getMyTasks(currentUser.getId(), status, pageable);
        return ResponseEntity.ok(new ApiResponse<>(true, "Tasks retrieved", tasks));
    }

    /**
     * Get all tasks in a team with optional status filter.
     * GET /api/tasks/team/1?status=IN_PROGRESS&page=0&size=10&sort=dueDate,asc
     */
    @GetMapping("/team/{teamId}")
    public ResponseEntity<ApiResponse<Page<TaskDto>>> getTasksByTeam(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long teamId,
            @RequestParam(required = false) TaskStatus status,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        Page<TaskDto> tasks = taskService.getTasksByTeam(
                currentUser.getId(), teamId, status, pageable);
        return ResponseEntity.ok(new ApiResponse<>(true, "Tasks retrieved", tasks));
    }

    /**
     * Search tasks by keyword within a team.
     * GET /api/tasks/search?teamId=1&keyword=bug
     */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<TaskDto>>> searchTasks(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestParam Long teamId,
            @RequestParam String keyword,
            @PageableDefault(size = 10) Pageable pageable) {
        Page<TaskDto> tasks = taskService.searchTasks(
                currentUser.getId(), teamId, keyword, pageable);
        return ResponseEntity.ok(new ApiResponse<>(true, "Search results", tasks));
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<ApiResponse<TaskDto>> updateTask(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long taskId,
            @Valid @RequestBody TaskRequest.Update request) {
        TaskDto task = taskService.updateTask(currentUser.getId(), taskId, request);
        return ResponseEntity.ok(new ApiResponse<>(true, "Task updated successfully", task));
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<ApiResponse<Void>> deleteTask(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PathVariable Long taskId) {
        taskService.deleteTask(currentUser.getId(), taskId);
        return ResponseEntity.ok(new ApiResponse<>(true, "Task deleted successfully"));
    }
}
