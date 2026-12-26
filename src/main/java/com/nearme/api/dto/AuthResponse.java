package com.nearme.api.dto;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        ProfileResponse profile
) {
}
