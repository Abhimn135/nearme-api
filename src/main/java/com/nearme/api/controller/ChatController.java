package com.nearme.api.controller;

import com.nearme.api.dto.ChatMessageDto;
import com.nearme.api.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/messages")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @MessageMapping("/chat.send")
    public void sendChatMessage(
            @Valid @Payload ChatMessageDto payload,
            Principal principal
    ) {
        if (principal == null) {
            return;
        }
        chatService.sendMessage(principal.getName(), payload);
    }

    @GetMapping("/{peerProfileId}")
    public List<ChatMessageDto> getConversation(
            Authentication authentication,
            @PathVariable UUID peerProfileId,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return chatService.getConversation(authentication.getName(), peerProfileId, limit);
    }
}
