package com.nearme.api.dto;

import java.time.Instant;
import java.util.UUID;

public record NearbyProfileResponse(
        UUID id,
        String displayName,
        String bio,
        String avatarUrl,
        Double latitude,
        Double longitude,
        boolean online,
        Instant lastSeenAt,
        double distanceMeters
) {
}
