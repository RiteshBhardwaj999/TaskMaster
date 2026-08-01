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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AuthService.
 *
 * Why unit tests instead of spinning up the full Spring context?
 *   These tests mock every collaborator (repository, password encoder, JWT provider)
 *   so they run in milliseconds with no database, no Spring container, and no network.
 *   This is where most business-logic bugs should be caught — fast feedback loops
 *   matter more here than realism. Slower, full-context tests belong in the
 *   integration suite (see AuthIntegrationTest).
 *
 * @ExtendWith(MockitoExtension.class) — wires up Mockito's annotation processing
 *   (@Mock, @InjectMocks) without needing a Spring context at all.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenProvider tokenProvider;
    @Mock
    private EntityMapper mapper;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private AuthService authService;

    private AuthRequest.Register registerRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new AuthRequest.Register();
        registerRequest.setFullName("Jane Doe");
        registerRequest.setEmail("jane@example.com");
        registerRequest.setPassword("password123");
    }

    @Test
    void register_withNewEmail_createsUserAndReturnsToken() {
        User savedUser = User.builder()
                .id(1L)
                .fullName("Jane Doe")
                .email("jane@example.com")
                .password("hashed-password")
                .build();

        when(userRepository.existsByEmail("jane@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        // Note: register() builds the response from the saved User entity directly,
        // not from authentication.getPrincipal() (that path is only used by login()).
        when(tokenProvider.generateToken(authentication)).thenReturn("test-jwt-token");

        AuthResponse response = authService.register(registerRequest);

        assertThat(response.getToken()).isEqualTo("test-jwt-token");
        assertThat(response.getEmail()).isEqualTo("jane@example.com");
        assertThat(response.getUserId()).isEqualTo(1L);
        // Password must never be stored in plain text — verify encode() was actually called
        verify(passwordEncoder).encode("password123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_withAlreadyRegisteredEmail_throwsBadRequestException() {
        when(userRepository.existsByEmail("jane@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already registered");

        // Must fail fast — no user should ever be persisted for a duplicate email
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_withValidCredentials_returnsTokenAndUserDetails() {
        AuthRequest.Login loginRequest = new AuthRequest.Login();
        loginRequest.setEmail("jane@example.com");
        loginRequest.setPassword("password123");

        User user = User.builder()
                .id(1L)
                .fullName("Jane Doe")
                .email("jane@example.com")
                .password("hashed-password")
                .build();

        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(new CustomUserDetails(user));
        when(tokenProvider.generateToken(authentication)).thenReturn("test-jwt-token");

        AuthResponse response = authService.login(loginRequest);

        assertThat(response.getToken()).isEqualTo("test-jwt-token");
        assertThat(response.getEmail()).isEqualTo("jane@example.com");
        assertThat(response.getFullName()).isEqualTo("Jane Doe");
    }

    @Test
    void getProfile_withExistingUser_returnsUserDto() {
        User user = User.builder().id(1L).fullName("Jane Doe").email("jane@example.com").build();
        UserDto expectedDto = UserDto.builder().id(1L).fullName("Jane Doe").email("jane@example.com").build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(mapper.toUserDto(user)).thenReturn(expectedDto);

        UserDto result = authService.getProfile(1L);

        assertThat(result.getEmail()).isEqualTo("jane@example.com");
    }

    @Test
    void getProfile_withUnknownUserId_throwsResourceNotFoundException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.getProfile(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void logout_blacklistsTheProvidedToken() {
        authService.logout("some-jwt-token");

        verify(tokenProvider).blacklistToken("some-jwt-token");
    }
}
