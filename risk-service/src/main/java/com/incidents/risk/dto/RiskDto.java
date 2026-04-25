package com.incidents.risk.dto;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class RiskDto {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ScoreRequest {
        private UUID incidentId;
        private String priority;
        private String category;
        private String status;
        private String description;
        private int openIncidentsByDepartment;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ScoreResponse {
        private UUID incidentId;
        private int score;             // 0–100
        private String level;          // LOW / MEDIUM / HIGH / CRITICAL
        private List<String> factors;  // raisons du score
        private LocalDateTime calculatedAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class SimilarityRequest {
        private UUID incidentId;
        private String title;
        private String description;
        private String category;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class SimilarityResponse {
        private UUID incidentId;
        private UUID similarIncidentId;
        private double similarityScore;   // 0.0–1.0
        private String similarTitle;
        private String matchReason;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DashboardResponse {
        private int totalOpenIncidents;
        private int criticalCount;
        private int highCount;
        private int mediumCount;
        private int lowCount;
        private double averageRiskScore;
        private List<CategoryStat> byCategory;
        private LocalDateTime generatedAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CategoryStat {
        private String category;
        private long count;
        private double avgRiskScore;
    }
}
