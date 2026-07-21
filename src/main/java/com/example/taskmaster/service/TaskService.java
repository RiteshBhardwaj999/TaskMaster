package com.example.taskmaster.service;

import com.example.taskmaster.dto.TaskDto;
import com.example.taskmaster.dto.TaskRequest;
import com.example.taskmaster.entity.Task;
import com.example.taskmaster.entity.Team;
import com.example.taskmaster.entity.User;
import com.example.taskmaster.enums.TaskPriority;
import com.example.taskmaster.enums.TaskStatus;
import com.example.taskmaster.exception.BadRequestException;
import com.example.taskmaster.exception.ResourceNotFoundException;
import com.example.taskmaster.exception.UnauthorizedException;
import com.example.taskmaster.mapper.EntityMapper;
import com.example.taskmaster.repository.TaskRepository;
import com.example.taskmaster.repository.TeamMembershipRepository;
import com.example.taskmaster.repository.TeamRepository;
import com.example.taskmaster.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Task business logic.
 *
 * Key pattern: Authorization checks before every operation.
 *   Before creating/updating/deleting a task, we verify the user is a member
 *   of the team the task belongs to. This prevents unauthorized access even
 *   if someone guesses a task ID.
 *
 * Pagination concept (Pageable):
 *   Instead of returning ALL tasks (could be thousands), we return a "page" of results.
 *   The client controls this with query parameters: ?page=0&size=10&sort=createdAt,desc
 *   Spring automatically parses these into a Pageable object.
 *   Page<Task> contains the results + metadata (total pages, total elements, etc.)
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final TeamMembershipRepository membershipRepository;
    private final EntityMapper mapper;
    private final NotificationService notificationService;

    /**
     * Create a new task within a team.
     */
    public TaskDto createTask(Long userId, TaskRequest.Create request) {
        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Team team = teamRepository.findById(request.getTeamId())
                .orElseThrow(() -> new ResourceNotFoundException("Team", "id", request.getTeamId()));

        // Verify the creator is a member of the team
        validateTeamMembership(userId, team.getId());

        Task task = Task.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .dueDate(request.getDueDate())
                .priority(request.getPriority() != null ? request.getPriority() : TaskPriority.MEDIUM)
                .status(TaskStatus.OPEN)
                .creator(creator)
                .team(team)
                .build();

        // If an assignee is specified, validate they're also in the team
        if (request.getAssigneeId() != null) {
            User assignee = userRepository.findById(request.getAssigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getAssigneeId()));
            validateTeamMembership(assignee.getId(), team.getId());
            task.setAssignee(assignee);
        }

        task = taskRepository.save(task);

        // Notify assignee if task is assigned
        if (task.getAssignee() != null) {
            notificationService.notifyTaskAssigned(task);
        }

        return mapper.toTaskDto(task);
    }

    /**
     * Get a task by ID. Only team members can view it.
     */
    @Transactional(readOnly = true)
    public TaskDto getTask(Long userId, Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
        validateTeamMembership(userId, task.getTeam().getId());
        return mapper.toTaskDto(task);
    }

    /**
     * Get all tasks in a team, with optional status filter.
     *
     * Pageable parameter is auto-populated by Spring from query params:
     *   GET /api/tasks?teamId=1&page=0&size=10&sort=dueDate,asc
     */
    @Transactional(readOnly = true)
    public Page<TaskDto> getTasksByTeam(Long userId, Long teamId,
                                        TaskStatus status, Pageable pageable) {
        validateTeamMembership(userId, teamId);

        Page<Task> tasks;
        if (status != null) {
            tasks = taskRepository.findByTeamIdAndStatus(teamId, status, pageable);
        } else {
            tasks = taskRepository.findByTeamId(teamId, pageable);
        }

        // .map() transforms each Task entity to a TaskDto
        return tasks.map(mapper::toTaskDto);
    }

    /**
     * Get tasks assigned to the current user, with optional status filter.
     */
    @Transactional(readOnly = true)
    public Page<TaskDto> getMyTasks(Long userId, TaskStatus status, Pageable pageable) {
        Page<Task> tasks;
        if (status != null) {
            tasks = taskRepository.findByAssigneeIdAndStatus(userId, status, pageable);
        } else {
            tasks = taskRepository.findByAssigneeId(userId, pageable);
        }
        return tasks.map(mapper::toTaskDto);
    }

    /**
     * Search tasks by keyword in title or description.
     */
    @Transactional(readOnly = true)
    public Page<TaskDto> searchTasks(Long userId, Long teamId,
                                     String keyword, Pageable pageable) {
        validateTeamMembership(userId, teamId);
        return taskRepository.searchByKeyword(teamId, keyword, pageable)
                .map(mapper::toTaskDto);
    }

    /**
     * Update a task. Uses partial update pattern — only non-null fields are changed.
     */
    public TaskDto updateTask(Long userId, Long taskId, TaskRequest.Update request) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
        validateTeamMembership(userId, task.getTeam().getId());

        if (request.getTitle() != null) task.setTitle(request.getTitle());
        if (request.getDescription() != null) task.setDescription(request.getDescription());
        if (request.getDueDate() != null) task.setDueDate(request.getDueDate());
        if (request.getStatus() != null) task.setStatus(request.getStatus());
        if (request.getPriority() != null) task.setPriority(request.getPriority());

        if (request.getAssigneeId() != null) {
            User assignee = userRepository.findById(request.getAssigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getAssigneeId()));
            validateTeamMembership(assignee.getId(), task.getTeam().getId());
            task.setAssignee(assignee);
            notificationService.notifyTaskAssigned(task);
        }

        task = taskRepository.save(task);
        notificationService.notifyTaskUpdated(task);
        return mapper.toTaskDto(task);
    }

    /**
     * Delete a task. Only the creator or a team admin/owner can delete.
     */
    public void deleteTask(Long userId, Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
        validateTeamMembership(userId, task.getTeam().getId());

        // Only creator can delete (or team admin — simplified here)
        if (!task.getCreator().getId().equals(userId)) {
            throw new UnauthorizedException("Only the task creator can delete this task");
        }

        taskRepository.delete(task);
    }

    /**
     * Helper: verify a user is a member of the team.
     * Throws UnauthorizedException if not.
     */
    private void validateTeamMembership(Long userId, Long teamId) {
        if (!membershipRepository.existsByUserIdAndTeamId(userId, teamId)) {
            throw new UnauthorizedException("You are not a member of this team");
        }
    }
}
