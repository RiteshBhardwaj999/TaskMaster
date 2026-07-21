package com.example.taskmaster.entity;

import com.example.taskmaster.enums.TeamRole;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Join entity between User and Team.
 *
 * Why not use @ManyToMany directly?
 *   Because we need extra data on the relationship — specifically the "role"
 *   (OWNER, ADMIN, MEMBER). @ManyToMany only creates a bare join table with
 *   two foreign keys. When you need attributes on the relationship itself,
 *   you model it as a separate entity with two @ManyToOne relationships.
 */
@Entity
@Table(name = "team_memberships",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "team_id"}))
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Enumerated(EnumType.STRING)  // Store as "OWNER", "ADMIN", "MEMBER" — not 0, 1, 2
    @Column(nullable = false)
    private TeamRole role;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime joinedAt;
}
