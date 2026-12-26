package com.nearme.api.controller;

import com.nearme.api.dto.LocationUpdateRequest;
import com.nearme.api.dto.NearbyProfileResponse;
import com.nearme.api.dto.ProfileResponse;
import com.nearme.api.dto.UpdateProfileRequest;
import com.nearme.api.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/profiles")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/me")
    public ProfileResponse getMyProfile(Authentication authentication) {
        return profileService.getMyProfile(authentication.getName());
    }

    @PutMapping("/me")
    public ProfileResponse updateMyProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return profileService.updateMyProfile(authentication.getName(), request);
    }

    @PutMapping("/me/location")
    public ProfileResponse updateMyLocation(
            Authentication authentication,
            @Valid @RequestBody LocationUpdateRequest request
    ) {
        return profileService.updateMyLocation(authentication.getName(), request);
    }

    @GetMapping("/nearby")
    public List<NearbyProfileResponse> findNearby(
            Authentication authentication,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(defaultValue = "5000") double radiusMeters,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return profileService.findNearby(authentication.getName(), lat, lng, radiusMeters, limit);
    }
}
