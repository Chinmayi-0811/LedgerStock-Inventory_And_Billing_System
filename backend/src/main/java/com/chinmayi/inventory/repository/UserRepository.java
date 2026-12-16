package com.chinmayi.inventory.repository;

import com.chinmayi.inventory.model.Role;
import com.chinmayi.inventory.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCase(String username);
    long countByRole(Role role);
}
