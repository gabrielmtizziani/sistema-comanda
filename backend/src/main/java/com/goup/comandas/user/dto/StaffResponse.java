package com.goup.comandas.user.dto;

import com.goup.comandas.user.entity.User;
import com.goup.comandas.user.entity.UserRole;
import java.time.Instant;
import java.util.UUID;

public record StaffResponse(UUID id, String name, String email, UserRole role, boolean active,
                            Instant createdAt, Instant updatedAt) {
    public static StaffResponse from(User user) {
        return new StaffResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                user.isActive(), user.getCreatedAt(), user.getUpdatedAt());
    }
}
