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
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException("Email already in use");
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UsernameAlreadyExistsException("Username already taken");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());

        User saved = userRepository.save(user);

        return new UserResponse(
                saved.getId(),
                saved.getActualUsername(),
                saved.getEmail(),
                saved.getCreatedAt()
        );
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {

        String email = request.getEmail();

        // find user, throw if not found
        User user = userRepository.findByEmail(email).orElseThrow(() -> new InvalidCredentialsException("Invalid credentials"));

        // verify password against stored hash
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid credentials");
        }

        // credentials valid — generate and return token
        return new LoginResponse(jwtService.generateToken(email));
    }
}
