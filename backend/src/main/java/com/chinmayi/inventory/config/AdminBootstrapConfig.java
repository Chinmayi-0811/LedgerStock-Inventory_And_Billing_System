package com.chinmayi.inventory.config;

import com.chinmayi.inventory.model.Role;
import com.chinmayi.inventory.model.User;
import com.chinmayi.inventory.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the initial ADMIN account on first startup using environment variables
 * (ADMIN_USERNAME, ADMIN_PASSWORD, ADMIN_FULL_NAME) without hardcoding credentials.
 */
@Component
public class AdminBootstrapConfig implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapConfig.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.admin-username:}")
    private String adminUsername;

    @Value("${app.bootstrap.admin-password:}")
    private String adminPassword;

    @Value("${app.bootstrap.admin-full-name:Store Administrator}")
    private String adminFullName;

    public AdminBootstrapConfig(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.countByRole(Role.ADMIN) > 0) {
            return;
        }

        if (adminUsername != null && !adminUsername.isBlank()
                && adminPassword != null && !adminPassword.isBlank()) {
            String normalizedUsername = adminUsername.trim();
            if (!userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
                User admin = new User(
                        normalizedUsername,
                        adminFullName == null || adminFullName.isBlank() ? "Store Administrator" : adminFullName.trim(),
                        passwordEncoder.encode(adminPassword),
                        Role.ADMIN
                );
                userRepository.save(admin);
                log.info("Created default ADMIN user '{}' from environment variables.", normalizedUsername);
            }
        } else {
            log.info("No ADMIN user exists and ADMIN_USERNAME/ADMIN_PASSWORD are unset. Complete first-run admin setup via /api/auth/bootstrap.");
        }
    }
}
