package com.chinmayi.inventory.service;

import com.chinmayi.inventory.dto.*;
import com.chinmayi.inventory.exception.DuplicateResourceException;
import com.chinmayi.inventory.exception.ResourceNotFoundException;
import com.chinmayi.inventory.model.Role;
import com.chinmayi.inventory.model.User;
import com.chinmayi.inventory.repository.UserRepository;
import com.chinmayi.inventory.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles user registration (STAFF only), credential authentication, JWT issuance,
 * and one-time initial ADMIN setup when no admin exists yet.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Value("${app.bootstrap.admin-username:}")
    private String envAdminUsername;

    @Value("${app.bootstrap.admin-password:}")
    private String envAdminPassword;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    /**
     * Public registration always assigns Role.STAFF to prevent privilege escalation.
     */
    @Transactional
    public AuthResponse registerStaff(RegisterRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Username '" + username + "' is already taken.");
        }

        User user = new User(
                username,
                request.fullName().trim(),
                passwordEncoder.encode(request.password()),
                Role.STAFF
        );
        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved.getUsername(), saved.getRole());

        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), toResponse(saved));
    }

    /**
     * Authenticates an existing user and returns a signed JWT token.
     */
    public AuthResponse login(LoginRequest request) {
        String username = request.username().trim();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, request.password())
        );

        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        String token = jwtService.generateToken(user.getUsername(), user.getRole());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), toResponse(user));
    }

    public UserResponse getCurrentUser(String username) {
        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return toResponse(user);
    }

    public BootstrapStatusResponse getBootstrapStatus() {
        boolean adminExists = userRepository.countByRole(Role.ADMIN) > 0;
        boolean envConfigured = envAdminUsername != null && !envAdminUsername.isBlank()
                && envAdminPassword != null && !envAdminPassword.isBlank();
        return new BootstrapStatusResponse(adminExists, envConfigured);
    }

    /**
     * One-time endpoint to claim the initial ADMIN account when running locally
     * without ADMIN_USERNAME / ADMIN_PASSWORD environment variables configured.
     */
    @Transactional
    public AuthResponse bootstrapFirstAdmin(RegisterRequest request) {
        if (userRepository.countByRole(Role.ADMIN) > 0) {
            throw new DuplicateResourceException("An administrator account already exists.");
        }
        String username = request.username().trim();
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Username '" + username + "' is already taken.");
        }

        User admin = new User(
                username,
                request.fullName().trim(),
                passwordEncoder.encode(request.password()),
                Role.ADMIN
        );
        User saved = userRepository.save(admin);
        String token = jwtService.generateToken(saved.getUsername(), saved.getRole());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), toResponse(saved));
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
