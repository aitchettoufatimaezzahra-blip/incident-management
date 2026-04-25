package com.incidents.voice.dto;

import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

public class VoiceDto {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TranscriptionResponse {
        private String transcribedText;
        private String language;
        private double confidence;
        private long durationMs;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class VoiceCommandResponse {
        private String transcribedText;
        private String intent;            // CREATE_INCIDENT, SEARCH, DIAGNOSE, UNKNOWN
        private String chatbotReply;
        private UUID conversationId;
        private boolean incidentSuggested;
        private LocalDateTime processedAt;
    }
}
