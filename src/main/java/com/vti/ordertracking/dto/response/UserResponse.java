package com.vti.ordertracking.dto.response;

import com.vti.ordertracking.enums.Role;
import java.time.LocalDateTime;

public record UserResponse(
        String id,
        String email,
        String phone,
        String fullName,
        Role role,
        String avatarUrl,
        boolean active,
        boolean emailVerified,
        boolean phoneVerified,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt) {
}
