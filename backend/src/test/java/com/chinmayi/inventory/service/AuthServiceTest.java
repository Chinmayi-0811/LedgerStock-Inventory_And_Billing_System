package com.chinmayi.inventory.service;

import com.chinmayi.inventory.dto.AuthResponse;
import com.chinmayi.inventory.dto.LoginRequest;
import com.chinmayi.inventory.dto.RegisterRequest;
import com.chinmayi.inventory.exception.DuplicateResourceException;
import com.chinmayi.inventory.model.Role;
import com.chinmayi.inventory.model.User;
import com.chinmayi.inventory.repository.UserRepository;
import com.chinmayi.inventory.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, authenticationManager, jwtService);
    }

    @Test
    void registerStaff_alwaysAssignsStaffRole() {
        RegisterRequest req = new RegisterRequest("ananya", "Ananya Rao", "secret123");

        when(userRepository.existsByUsernameIgnoreCase("ananya")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwtService.generateToken("ananya", Role.STAFF)).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.registerStaff(req);

        assertEquals(Role.STAFF, response.user().role());
        assertEquals("jwt-token", response.token());
    }

    @Test
    void registerStaff_throwsConflict_whenUsernameExists() {
        RegisterRequest req = new RegisterRequest("existing", "Existing User", "secret123");
        when(userRepository.existsByUsernameIgnoreCase("existing")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.registerStaff(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_returnsJwtForValidCredentials() {
        User user = new User("admin", "Store Admin", "$2a$10$hashed", Role.ADMIN);
        user.setId(1L);

        when(userRepository.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(user));
        when(jwtService.generateToken("admin", Role.ADMIN)).thenReturn("admin-jwt");
        when(jwtService.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.login(new LoginRequest("admin", "pass123"));

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        assertEquals("admin-jwt", response.token());
        assertEquals(Role.ADMIN, response.user().role());
    }
}
