package com.incidents.chatbot.repository;

import com.incidents.chatbot.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    List<Conversation> findByUserId(UUID userId);
    List<Conversation> findByUserIdAndStatus(UUID userId, Conversation.ConversationStatus status);

    @Query("SELECT c FROM Conversation c WHERE c.userId = :userId ORDER BY c.createdAt DESC")
    List<Conversation> findByUserIdOrderByCreatedAtDesc(UUID userId);

    long countByStatus(Conversation.ConversationStatus status);
}
