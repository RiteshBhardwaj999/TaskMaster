package com.example.taskmaster.security;

import com.example.taskmaster.entity.User;
import com.example.taskmaster.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Spring Security calls this service to load user data during authentication.
 *
 * Flow:
 *   1. User submits email + password
 *   2. Spring Security calls loadUserByUsername(email)
 *   3. We fetch the User from the database
 *   4. Wrap it in CustomUserDetails and return it
 *   5. Spring Security compares the submitted password against the stored hash
 *
 * @RequiredArgsConstructor (Lombok) generates a constructor for all final fields.
 * Spring auto-injects UserRepository through this constructor (constructor injection).
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));
        return new CustomUserDetails(user);
    }
}
