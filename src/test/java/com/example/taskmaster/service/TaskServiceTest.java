package com.example.taskmaster.service;

import com.example.taskmaster.dto.TaskDto;
import com.example.taskmaster.dto.TaskRequest;
import com.example.taskmaster.entity.Task;
import com.example.taskmaster.entity.Team;
import com.example.taskmaster.entity.User;
import com.example.taskmaster.enums.TaskPriority;
import com.example.taskmaster.enums.TaskStatus;
import com.example.taskmaster.exception.ResourceNotFoundException;
import com.example.taskmaster.exception.UnauthorizedException;
import com.example.taskmaster.mapper.EntityMapper;
import com.example.taskmaster.repository.TaskRepository;
import com.example.taskmaster.repository.TeamMembershipRepository;
import com.example.taskmaster.repository.TeamRepository;
import com.example.taskmaster.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for TaskService, focused on the authorization rule that underpins
 * the whole collaboration model: a user can only create/view/modify a task if
 * they're a member of the team that task belongs to (validateTeamMembership).
 *
 * NotificationService is mocked out — WebSocket delivery is not what this test
 * class is verifying; that responsibility belongs to NotificationService's own tests.
 */
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private TeamRepository teamRepository;
    @Mock
    private TeamMembershipRepository membershipRepository;
    @Mock
    private EntityMapper mapper;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private TaskService taskService;

    private User creator;
    private Team team;
    private TaskRequest.Create createRequest;

    @BeforeEach
    void setUp() {
        creator = User.builder().id(1L).fullName("Jane Doe").email("jane@example.com").build();
        team = Team.builder().id(10L).name("Backend Team").build();

        createRequest = new TaskRequest.Create();
        createRequest.setTitle("Fix login bug");
        createRequest.setDescription("Users can't log in with special characters");
        createRequest.setTeamId(10L);
    }

    @Test
    void createTask_whenUserIsTeamMember_savesAndReturnsTask() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(creator));
        when(teamRepository.findById(10L)).thenReturn(Optional.of(team));
        when(membershipRepository.existsByUserIdAndTeamId(1L, 10L)).thenReturn(true);
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toTaskDto(any(Task.class))).thenReturn(TaskDto.builder().title("Fix login bug").build());

        TaskDto result = taskService.createTask(1L, createRequest);

        assertThat(result.getTitle()).isEqualTo("Fix login bug");

        // Verify the task was built with sane defaults: OPEN status, MEDIUM priority when unspecified
        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(taskCaptor.capture());
        Task savedTask = taskCaptor.getValue();
        assertThat(savedTask.getStatus()).isEqualTo(TaskStatus.OPEN);
        assertThat(savedTask.getPriority()).isEqualTo(TaskPriority.MEDIUM);
        assertThat(savedTask.getCreator()).isEqualTo(creator);
        assertThat(savedTask.getTeam()).isEqualTo(team);

        // No assignee was set, so no assignment notification should fire
        verify(notificationService, never()).notifyTaskAssigned(any());
    }

    @Test
    void createTask_whenUserIsNotTeamMember_throwsUnauthorizedAndNeverSaves() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(creator));
        when(teamRepository.findById(10L)).thenReturn(Optional.of(team));
        when(membershipRepository.existsByUserIdAndTeamId(1L, 10L)).thenReturn(false);

        assertThatThrownBy(() -> taskService.createTask(1L, createRequest))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("not a member");

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void createTask_whenTeamDoesNotExist_throwsResourceNotFoundException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(creator));
        when(teamRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.createTask(1L, createRequest))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    void getTask_whenUserNotInTeam_throwsUnauthorized() {
        Task task = Task.builder().id(5L).title("Some task").creator(creator).team(team).build();

        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(membershipRepository.existsByUserIdAndTeamId(2L, 10L)).thenReturn(false);

        assertThatThrownBy(() -> taskService.getTask(2L, 5L))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void deleteTask_whenRequesterIsNotCreator_throwsUnauthorized() {
        User otherUser = User.builder().id(2L).fullName("Other User").build();
        Task task = Task.builder().id(5L).title("Some task").creator(creator).team(team).build();

        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(membershipRepository.existsByUserIdAndTeamId(2L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> taskService.deleteTask(2L, 5L))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("creator");

        verify(taskRepository, never()).delete(any(Task.class));
    }

    @Test
    void deleteTask_whenRequesterIsCreator_deletesTask() {
        Task task = Task.builder().id(5L).title("Some task").creator(creator).team(team).build();

        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(membershipRepository.existsByUserIdAndTeamId(1L, 10L)).thenReturn(true);

        taskService.deleteTask(1L, 5L);

        verify(taskRepository).delete(task);
    }
}
