package com.goup.comandas.auth.security;

import com.goup.comandas.user.entity.UserRole;

import java.security.Principal;
import java.util.UUID;

public record AuthenticatedUser(
        UUID userId,
        UUID tenantId,
        String email,
        UserRole role
) implements Principal {

    @Override
    public String getName() {
        return email;
    }
}
