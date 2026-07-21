package com.example.taskmaster.repository;

import com.example.taskmaster.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TeamRepository extends JpaRepository<Team, Long> {

    /**
     * Find all teams that a user belongs to.
     *
     * This uses JPQL (Java Persistence Query Language), not raw SQL.
     * JPQL uses entity names (Team, TeamMembership) and field names (memberships, user, id)
     * instead of table/column names. Hibernate translates it to SQL.
     *
     * Why JPQL over native SQL?
     *   - Database-agnostic: works with MySQL, PostgreSQL, etc.
     *   - Type-safe: references Java fields, so typos are caught at startup.
     */
    @Query("SELECT t FROM Team t JOIN t.memberships m WHERE m.user.id = :userId")
    List<Team> findTeamsByUserId(@Param("userId") Long userId);
}
