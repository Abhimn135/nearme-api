package com.nearme.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Display name is required")
        @Size(min = 2, max = 80, message = "Display name must be between 2 and 80 characters")
        String displayName,

        @Size(max = 280, message = "Bio must be 280 characters or fewer")
        String bio,

        @Size(max = 512, message = "Avatar URL must be 512 characters or fewer")
        String avatarUrl
) {
}
