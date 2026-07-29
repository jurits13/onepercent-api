package com.onepercent.onepercent_api.service;

import com.onepercent.onepercent_api.dto.request.LoginRequest;
import com.onepercent.onepercent_api.dto.request.RegisterRequest;
import com.onepercent.onepercent_api.dto.response.LoginResponse;
import com.onepercent.onepercent_api.dto.response.UserResponse;
import com.onepercent.onepercent_api.entity.User;
import com.onepercent.onepercent_api.exception.EmailAlreadyExistsException;
import com.onepercent.onepercent_api.exception.InvalidCredentialsException;
import com.onepercent.onepercent_api.exception.UsernameAlreadyExistsException;
import com.onepercent.onepercent_api.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    // Test data — you create these in setUp()
    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User existingUser;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setEmail("juri@example.com");
        registerRequest.setUsername("juri");
        registerRequest.setPassword("password123");

        loginRequest = new LoginRequest();
        loginRequest.setEmail("juri@example.com");
        loginRequest.setPassword("password123");

        existingUser = new User();
        existingUser.setId(UUID.randomUUID());
        existingUser.setEmail("juri@example.com");
        existingUser.setUsername("juri");
        existingUser.setPasswordHash("$2a$10$hashedpassword");
        existingUser.setCreatedAt(Instant.now());
    }

    @Test
    void register_whenEmailAlreadyExists_throwsEmailAlreadyExistsException() {

        when(userRepository.existsByEmail("juri@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest)).isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    void register_whenUsernameAlreadyTaken_throwsUsernameAlreadyExistsException() {

        when(userRepository.existsByEmail("juri@example.com")).thenReturn(false);
        when(userRepository.existsByUsername("juri")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest)).isInstanceOf(UsernameAlreadyExistsException.class);
    }

    @Test
    void register_whenValidRequest_returnsUserResponse() {

        when(userRepository.existsByEmail("juri@example.com")).thenReturn(false);
        when(userRepository.existsByUsername("juri")).thenReturn(false);

        when(passwordEncoder.encode(any())).thenReturn("hashedpassword");

        when(userRepository.save(any())).thenReturn(existingUser);

        UserResponse response = authService.register(registerRequest);

        assertThat(response.getEmail()).isEqualTo("juri@example.com");
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void login_whenUserNotFound_throwsInvalidCredentialsException() {
        when(userRepository.findByEmail("juri@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(loginRequest)).isInstanceOf(InvalidCredentialsException.class);

    }

    @Test
    void login_whenPasswordIsWrong_throwsInvalidCredentialsException() {

        when(userRepository.findByEmail("juri@example.com")).thenReturn(Optional.of(existingUser));

        when(passwordEncoder.matches(any(), any())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(loginRequest)).isInstanceOf(InvalidCredentialsException.class);

    }

    @Test
    void login_whenValidCredentials_returnsLoginResponseWithToken() {

        when(userRepository.findByEmail("juri@example.com")).thenReturn(Optional.of(existingUser));

        when(passwordEncoder.matches(any(), any())).thenReturn(true);

        when(jwtService.generateToken("juri@example.com")).thenReturn("jwt.token.here");

        LoginResponse response = authService.login(loginRequest);

        assertThat(response.getToken()).isEqualTo("jwt.token.here");

    }
}