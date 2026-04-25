package com.incidents.incident.dto;

import com.incidents.incident.entity.Incident;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class IncidentDto {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "Le titre est obligatoire")
        private String title;

        @NotBlank(message = "La description est obligatoire")
        private String description;

        @NotNull(message = "La priorité est obligatoire")
        private Incident.Priority priority;

        @NotNull(message = "La catégorie est obligatoire")
        private Incident.Category category;

        private String department;
        private UUID reportedBy;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class UpdateRequest {
        private String title;
        private String description;
        private Incident.Priority priority;
        private Incident.Category category;
        private Incident.IncidentStatus status;
        private UUID assignedTo;
        private String aiDiagnosis;
        private Integer riskScore;
        private String similarIncidentId;
        private Double similarityScore;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class Response {
        private UUID id;
        private String title;
        private String description;
        private Incident.IncidentStatus status;
        private Incident.Priority priority;
        private Incident.Category category;
        private UUID reportedBy;
        private UUID assignedTo;
        private String department;
        private Integer riskScore;
        private String aiDiagnosis;
        private String similarIncidentId;
        private Double similarityScore;
        private List<CommentDto.Response> comments;
        private List<AttachmentDto.Response> attachments;
        private LocalDateTime resolvedAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class Summary {
        private UUID id;
        private String title;
        private Incident.IncidentStatus status;
        private Incident.Priority priority;
        private Incident.Category category;
        private UUID reportedBy;
        private UUID assignedTo;
        private Integer riskScore;
        private LocalDateTime createdAt;
    }
}
