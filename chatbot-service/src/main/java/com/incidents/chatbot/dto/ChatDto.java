package com.incidents.chatbot.dto;

import com.incidents.chatbot.entity.ChatMessage;
import com.incidents.chatbot.entity.Conversation;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class ChatDto {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class StartRequest {
        private UUID userId;
        private String initialMessage;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class MessageRequest {
        private UUID conversationId;
        private UUID userId;
        private String message;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class MessageResponse {
        private UUID messageId;
        private UUID conversationId;
        private String userMessage;
        private String assistantReply;
        private List<String> suggestedActions;
        private boolean incidentSuggested;
        private IncidentSuggestion incidentSuggestion;
        private LocalDateTime timestamp;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class IncidentSuggestion {
        private String title;
        private String description;
        private String priority;
        private String category;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ConversationResponse {
        private UUID id;
        private UUID userId;
        private UUID incidentId;
        private String sessionTitle;
        private Conversation.ConversationStatus status;
        private List<MessageDto> messages;
        private LocalDateTime createdAt;
        private LocalDateTime closedAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class MessageDto {
        private UUID id;
        private ChatMessage.MessageRole role;
        private String content;
        private LocalDateTime createdAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ConvertToIncidentRequest {
        private UUID conversationId;
        private UUID userId;
        private String title;
        private String priority;
        private String category;
    }
}
