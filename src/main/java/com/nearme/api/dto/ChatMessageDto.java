package com.nearme.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record ChatMessageDto(
        UUID id,
        UUID senderProfileId,
        String senderDisplayName,
        @NotNull(message = "Recipient profile ID is required")
        UUID recipientProfileId,
        @NotBlank(message = "Message content cannot be blank")
        @Size(max = 2000, message = "Message must be 2000 characters or fewer")
        String content,
        Instant sentAt
) {
}
