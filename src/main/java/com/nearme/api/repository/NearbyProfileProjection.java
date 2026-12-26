package com.nearme.api.repository;

import java.time.Instant;
import java.util.UUID;

public interface NearbyProfileProjection {
    UUID getId();
    String getDisplayName();
    String getBio();
    String getAvatarUrl();
    Double getLatitude();
    Double getLongitude();
    Boolean getOnline();
    Instant getLastSeenAt();
    Double getDistanceMeters();
}
