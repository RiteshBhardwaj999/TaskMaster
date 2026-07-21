package com.example.taskmaster.service;

import com.example.taskmaster.dto.CommentDto;
import com.example.taskmaster.dto.CommentRequest;
import com.example.taskmaster.entity.Comment;
import com.example.taskmaster.entity.Task;
import com.example.taskmaster.entity.User;
import com.example.taskmaster.exception.ResourceNotFoundException;
import com.example.taskmaster.exception.UnauthorizedException;
import com.example.taskmaster.mapper.EntityMapper;
import com.example.taskmaster.repository.CommentRepository;
import com.example.taskmaster.repository.TaskRepository;
import com.example.taskmaster.repository.TeamMembershipRepository;
import com.example.taskmaster.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CommentService {

    private final CommentRepository commentRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TeamMembershipRepository membershipRepository;
    private final EntityMapper mapper;
    private final NotificationService notificationService;

    /**
     * Add a comment to a task.
     * User must be a member of the team the task belongs to.
     */
    public CommentDto addComment(Long userId, Long taskId, CommentRequest request) {
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));

        validateTeamMembership(userId, task.getTeam().getId());

        Comment comment = Comment.builder()
                .content(request.getContent())
                .task(task)
                .author(author)
                .build();

        comment = commentRepository.save(comment);
        notificationService.notifyCommentAdded(task, comment);
        return mapper.toCommentDto(comment);
    }

    /**
     * Get all comments for a task, paginated and ordered by newest first.
     */
    @Transactional(readOnly = true)
    public Page<CommentDto> getComments(Long userId, Long taskId, Pageable pageable) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
        validateTeamMembership(userId, task.getTeam().getId());

        return commentRepository.findByTaskIdOrderByCreatedAtDesc(taskId, pageable)
                .map(mapper::toCommentDto);
    }

    /**
     * Delete a comment. Only the author can delete their own comment.
     */
    public void deleteComment(Long userId, Long commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", "id", commentId));

        if (!comment.getAuthor().getId().equals(userId)) {
            throw new UnauthorizedException("You can only delete your own comments");
        }

        commentRepository.delete(comment);
    }

    private void validateTeamMembership(Long userId, Long teamId) {
        if (!membershipRepository.existsByUserIdAndTeamId(userId, teamId)) {
            throw new UnauthorizedException("You are not a member of this team");
        }
    }
}
