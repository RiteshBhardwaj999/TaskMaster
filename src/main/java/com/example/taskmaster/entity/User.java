package com.example.taskmaster.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * User entity — maps to the "users" table.
 *
 * Why @Table(name = "users")?
 *   "user" is a reserved keyword in MySQL, so we use "users" to avoid conflicts.
 *
 * Why @JsonIgnore on password?
 *   We never want to accidentally serialize the password hash in API responses.
 *   But we handle this via DTOs anyway — entities should never be returned directly.
 */
@Entity
@Table(name = "users")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // Auto-increment in MySQL
    private Long id;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false)
    private String password;  // Stored as BCrypt hash, never plain text

    @Column(length = 500)
    private String bio;

    @CreationTimestamp  // Hibernate auto-sets this on INSERT
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp  // Hibernate auto-sets this on UPDATE
    private LocalDateTime updatedAt;

    // A user can be a member of many teams (through TeamMembership)
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<TeamMembership> teamMemberships = new ArrayList<>();

    // Tasks created by this user
    @OneToMany(mappedBy = "creator")
    @Builder.Default
    private List<Task> createdTasks = new ArrayList<>();

    // Tasks assigned to this user
    @OneToMany(mappedBy = "assignee")
    @Builder.Default
    private List<Task> assignedTasks = new ArrayList<>();
}
