package com.example.taskmaster.security;

import com.example.taskmaster.entity.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

/**
 * Bridges our User entity with Spring Security's UserDetails interface.
 *
 * Why do we need this?
 *   Spring Security doesn't know about our User entity. It works with UserDetails.
 *   This adapter wraps our User entity and exposes the fields Spring Security needs:
 *   - getUsername() → returns email (used as the unique identifier)
 *   - getPassword() → returns the hashed password (for credential checking)
 *   - getAuthorities() → returns roles/permissions
 *
 *   We also add custom fields (id, fullName) that our app needs.
 */
@Getter
public class CustomUserDetails implements UserDetails {

    private final Long id;
    private final String email;
    private final String password;
    private final String fullName;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.password = user.getPassword();
        this.fullName = user.getFullName();
        this.authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override
    public String getUsername() {
        return email;  // We use email as the username
    }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return true; }
}
