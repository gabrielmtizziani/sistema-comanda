package com.goup.comandas.auth.dto;

public record LoginResponse(
        String accessToken,
        long expiresIn,
        UserResponse user
) {
}
