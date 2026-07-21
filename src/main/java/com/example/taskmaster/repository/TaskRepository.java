package com.example.taskmaster.repository;

import com.example.taskmaster.entity.Task;
import com.example.taskmaster.enums.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * TaskRepository demonstrates:
 *   1. Pagination with Pageable — Spring slices results into pages automatically
 *   2. Complex JPQL queries with multiple conditions and LIKE for search
 *   3. Combining query derivation with custom @Query
 */
@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    // Find tasks assigned to a specific user
    Page<Task> findByAssigneeId(Long assigneeId, Pageable pageable);

    // Find tasks by team
    Page<Task> findByTeamId(Long teamId, Pageable pageable);

    // Find tasks by status within a team
    Page<Task> findByTeamIdAndStatus(Long teamId, TaskStatus status, Pageable pageable);

    // Find tasks assigned to a user with a specific status
    Page<Task> findByAssigneeIdAndStatus(Long assigneeId, TaskStatus status, Pageable pageable);

    /**
     * Search tasks by title or description within a team.
     * LOWER() makes the search case-insensitive.
     * LIKE with % wildcards enables partial matching.
     */
    @Query("SELECT t FROM Task t WHERE t.team.id = :teamId " +
           "AND (LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Task> searchByKeyword(@Param("teamId") Long teamId,
                               @Param("keyword") String keyword,
                               Pageable pageable);
}
