package com.nearme.api.repository;

import com.nearme.api.entity.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    @Query("""
            SELECT m FROM ChatMessage m
            JOIN FETCH m.sender s
            JOIN FETCH m.recipient r
            WHERE (s.id = :profileA AND r.id = :profileB)
               OR (s.id = :profileB AND r.id = :profileA)
            ORDER BY m.sentAt DESC
            """)
    List<ChatMessage> findConversation(
            @Param("profileA") UUID profileA,
            @Param("profileB") UUID profileB,
            Pageable pageable
    );
}
