package com.example.taskmaster.service;

import com.example.taskmaster.dto.AuthRequest;
import com.example.taskmaster.dto.AuthResponse;
import com.example.taskmaster.dto.UserDto;
import com.example.taskmaster.entity.User;
import com.example.taskmaster.exception.BadRequestException;
import com.example.taskmaster.exception.ResourceNotFoundException;
import com.example.taskmaster.mapper.EntityMapper;
import com.example.taskmaster.repository.UserRepository;
import com.example.taskmaster.security.CustomUserDetails;
import com.example.taskmaster.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles user registration, login, profile management, and logout.
 *
 * @Transactional ensures database operations are atomic:
 *   - If any operation fails, all changes are rolled back
 *   - Without it, you could end up with partial data (e.g., user created but password not saved)
 *
 * @RequiredArgsConstructor: Lombok generates a constructor with all final fields.
 *   Spring uses constructor injection to provide these dependencies automatically.
 *   This is preferred over @Autowired field injection because:
 *   1. Dependencies are clearly visible in the constructor
 *   2. Fields can be final (immutable)
 *   3. Easier to test (just pass mocks to the constructor)
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final EntityMapper mapper;

    /**
     * Register a new user.
     * Steps: validate email uniqueness → hash password → save → generate JWT
     */
    public AuthResponse register(AuthRequest.Register request) {
        // Check if email is already taken
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email is already registered");
        }

        // Create user with hashed password
        // BCrypt automatically generates a random salt and includes it in the hash
        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .build();

        user = userRepository.save(user);

        // Auto-login after registration: authenticate and generate token
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        String token = tokenProvider.generateToken(authentication);
        return new AuthResponse(token, user.getId(), user.getEmail(), user.getFullName());
    }

    /**
     * Login an existing user.
     * AuthenticationManager does the heavy lifting:
     *   1. Calls CustomUserDetailsService.loadUserByUsername(email)
     *   2. Compares submitted password with stored BCrypt hash
     *   3. Throws BadCredentialsException if mismatch
     */
    public AuthResponse login(AuthRequest.Login request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String token = tokenProvider.generateToken(authentication);

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return new AuthResponse(token, userDetails.getId(), userDetails.getUsername(), userDetails.getFullName());
    }

    /**
     * Get the current authenticated user's profile.
     */
    @Transactional(readOnly = true)  // Optimization: tells Hibernate this won't modify data
    public UserDto getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        return mapper.toUserDto(user);
    }

    /**
     * Update the current user's profile.
     * Only updates fields that are non-null in the request (partial update pattern).
     */
    public UserDto updateProfile(Long userId, AuthRequest.UpdateProfile request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if (request.getFullName() != null) {
            user.setFullName(request.getFullName());
        }
        if (request.getBio() != null) {
            user.setBio(request.getBio());
        }

        user = userRepository.save(user);
        return mapper.toUserDto(user);
    }

    /**
     * Logout — blacklist the current JWT token.
     * The token will be rejected on subsequent requests.
     */
    public void logout(String token) {
        tokenProvider.blacklistToken(token);
    }
}
