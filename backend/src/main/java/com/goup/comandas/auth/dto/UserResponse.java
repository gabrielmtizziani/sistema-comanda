package com.goup.comandas.auth.dto;

import com.goup.comandas.user.entity.User;
import com.goup.comandas.user.entity.UserRole;

import java.util.UUID;

public record UserResponse(
        UUID id,
        String name,
        String email,
        UserRole role
) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
