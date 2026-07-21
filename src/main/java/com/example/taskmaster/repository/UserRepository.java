package com.example.taskmaster.repository;

import com.example.taskmaster.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for User entity.
 *
 * JpaRepository<User, Long> means:
 *   - User = the entity type this repo manages
 *   - Long = the type of the entity's primary key (@Id field)
 *
 * You get CRUD operations for free: save(), findById(), findAll(), deleteById(), etc.
 *
 * "Query derivation" — Spring generates SQL from method names:
 *   findByEmail → SELECT * FROM users WHERE email = ?
 *   existsByEmail → SELECT COUNT(*) > 0 FROM users WHERE email = ?
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
