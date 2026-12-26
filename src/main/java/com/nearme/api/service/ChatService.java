package com.nearme.api.service;

import com.nearme.api.dto.ChatMessageDto;
import com.nearme.api.entity.ChatMessage;
import com.nearme.api.entity.Profile;
import com.nearme.api.exception.ApiException;
import com.nearme.api.repository.ChatMessageRepository;
import com.nearme.api.repository.ProfileRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final ProfileRepository profileRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatService(
            ChatMessageRepository chatMessageRepository,
            ProfileRepository profileRepository,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.chatMessageRepository = chatMessageRepository;
        this.profileRepository = profileRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public ChatMessageDto sendMessage(String senderEmail, ChatMessageDto request) {
        if (request.recipientProfileId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Recipient profile ID is required");
        }
        String trimmedContent = request.content() == null ? "" : request.content().trim();
        if (trimmedContent.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message content cannot be blank");
        }

        Profile sender = profileRepository.findByUserEmail(senderEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Sender profile not found"));

        Profile recipient = profileRepository.findByIdWithUser(request.recipientProfileId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recipient profile not found"));

        ChatMessage saved = chatMessageRepository.save(new ChatMessage(sender, recipient, trimmedContent));
        ChatMessageDto dto = toDto(saved);

        messagingTemplate.convertAndSendToUser(
                recipient.getUser().getEmail(),
                "/queue/messages",
                dto
        );
        if (!recipient.getId().equals(sender.getId())) {
            messagingTemplate.convertAndSendToUser(
                    sender.getUser().getEmail(),
                    "/queue/messages",
                    dto
            );
        }

        return dto;
    }

    @Transactional(readOnly = true)
    public List<ChatMessageDto> getConversation(String currentUserEmail, UUID peerProfileId, int limit) {
        Profile me = profileRepository.findByUserEmail(currentUserEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Profile not found"));

        int boundedLimit = Math.max(1, Math.min(200, limit));
        List<ChatMessage> descending = chatMessageRepository.findConversation(
                me.getId(),
                peerProfileId,
                PageRequest.of(0, boundedLimit)
        );

        List<ChatMessageDto> result = descending.stream().map(this::toDto).toList();
        List<ChatMessageDto> chronological = new java.util.ArrayList<>(result);
        Collections.reverse(chronological);
        return chronological;
    }

    private ChatMessageDto toDto(ChatMessage message) {
        return new ChatMessageDto(
                message.getId(),
                message.getSender().getId(),
                message.getSender().getDisplayName(),
                message.getRecipient().getId(),
                message.getContent(),
                message.getSentAt()
        );
    }
}
