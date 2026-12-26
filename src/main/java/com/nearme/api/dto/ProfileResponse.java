package com.nearme.api.dto;

import java.time.Instant;
import java.util.UUID;

public record ProfileResponse(
        UUID id,
        String email,
        String displayName,
        String bio,
        String avatarUrl,
        Double latitude,
        Double longitude,
        boolean online,
        Instant lastSeenAt
) {
}
