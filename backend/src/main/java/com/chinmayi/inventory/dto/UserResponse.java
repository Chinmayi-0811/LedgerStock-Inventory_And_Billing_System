package com.chinmayi.inventory.dto;

import com.chinmayi.inventory.model.Role;
import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        Role role,
        LocalDateTime createdAt
) {
}
