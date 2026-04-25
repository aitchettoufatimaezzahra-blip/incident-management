package com.incidents.incident.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

public class AttachmentDto {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class Response {
        private UUID id;
        private String fileName;
        private String fileType;
        private Long fileSize;
        private String downloadUrl;
        private UUID uploadedBy;
        private LocalDateTime uploadedAt;
    }
}
