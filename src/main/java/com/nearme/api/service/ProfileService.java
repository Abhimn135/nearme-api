package com.nearme.api.service;

import com.nearme.api.dto.LocationUpdateRequest;
import com.nearme.api.dto.NearbyProfileResponse;
import com.nearme.api.dto.ProfileResponse;
import com.nearme.api.dto.UpdateProfileRequest;
import com.nearme.api.entity.Profile;
import com.nearme.api.exception.ApiException;
import com.nearme.api.repository.NearbyProfileProjection;
import com.nearme.api.repository.ProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ProfileService {

    private static final double MIN_RADIUS_METERS = 100.0;
    private static final double MAX_RADIUS_METERS = 100_000.0;
    private static final int MIN_LIMIT = 1;
    private static final int MAX_LIMIT = 100;

    private final ProfileRepository profileRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public ProfileService(
            ProfileRepository profileRepository,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.profileRepository = profileRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional(readOnly = true)
    public Profile getCurrentProfileEntity(String email) {
        return profileRepository.findByUserEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Profile not found"));
    }

    @Transactional(readOnly = true)
    public ProfileResponse getMyProfile(String email) {
        return toResponse(getCurrentProfileEntity(email));
    }

    @Transactional
    public ProfileResponse updateMyProfile(String email, UpdateProfileRequest request) {
        Profile profile = getCurrentProfileEntity(email);
        profile.setDisplayName(request.displayName().trim());
        profile.setBio(request.bio() == null ? "" : request.bio().trim());
        if (request.avatarUrl() != null) {
            String trimmedUrl = request.avatarUrl().trim();
            profile.setAvatarUrl(trimmedUrl.isEmpty() ? null : trimmedUrl);
        }
        return toResponse(profileRepository.save(profile));
    }

    @Transactional
    public ProfileResponse updateMyLocation(String email, LocationUpdateRequest request) {
        Profile profile = getCurrentProfileEntity(email);
        profileRepository.updateLocation(profile.getId(), request.latitude(), request.longitude());

        Profile refreshed = profileRepository.findByIdWithUser(profile.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Profile not found"));

        messagingTemplate.convertAndSend(
                "/topic/presence",
                Map.of(
                        "profileId", refreshed.getId().toString(),
                        "displayName", refreshed.getDisplayName(),
                        "online", refreshed.isOnline()
                )
        );
        return toResponse(refreshed);
    }

    @Transactional(readOnly = true)
    public List<NearbyProfileResponse> findNearby(
            String email,
            Double latitude,
            Double longitude,
            double radiusMeters,
            int limit
    ) {
        Profile me = getCurrentProfileEntity(email);

        Double searchLat = latitude != null ? latitude : me.getLatitude();
        Double searchLng = longitude != null ? longitude : me.getLongitude();
        if (searchLat == null || searchLng == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Provide lat/lng query params or update your profile location first"
            );
        }
        if (searchLat < -90.0 || searchLat > 90.0 || searchLng < -180.0 || searchLng > 180.0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Coordinates out of valid range");
        }

        double boundedRadius = Math.max(MIN_RADIUS_METERS, Math.min(MAX_RADIUS_METERS, radiusMeters));
        int boundedLimit = Math.max(MIN_LIMIT, Math.min(MAX_LIMIT, limit));

        List<NearbyProfileProjection> matches = profileRepository.findNearbyProfiles(
                me.getId(),
                searchLat,
                searchLng,
                boundedRadius,
                boundedLimit
        );

        return matches.stream()
                .map(p -> new NearbyProfileResponse(
                        p.getId(),
                        p.getDisplayName(),
                        p.getBio(),
                        p.getAvatarUrl(),
                        p.getLatitude(),
                        p.getLongitude(),
                        Boolean.TRUE.equals(p.getOnline()),
                        p.getLastSeenAt(),
                        p.getDistanceMeters() == null ? 0.0 : Math.round(p.getDistanceMeters() * 10.0) / 10.0
                ))
                .toList();
    }

    public ProfileResponse toResponse(Profile profile) {
        return new ProfileResponse(
                profile.getId(),
                profile.getUser().getEmail(),
                profile.getDisplayName(),
                profile.getBio(),
                profile.getAvatarUrl(),
                profile.getLatitude(),
                profile.getLongitude(),
                profile.isOnline(),
                profile.getLastSeenAt()
        );
    }
}
