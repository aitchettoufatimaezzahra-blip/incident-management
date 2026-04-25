package com.incidents.analytics.dto;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class AnalyticsDto {

    // ── Radar / Tendances ────────────────────────────────────────────────────

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class ThreatRadarResponse {
        private List<RadarPoint> points;        // Points du radar (catégorie → score)
        private int globalThreatLevel;          // 0–100
        private String globalThreatLabel;       // LOW / MODERATE / HIGH / CRITICAL
        private List<String> topThreats;        // 3 menaces principales
        private LocalDateTime generatedAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class RadarPoint {
        private String axis;     // Catégorie (NETWORK, SECURITY…)
        private double value;    // Score 0–100
        private long count;      // Nombre d'incidents
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TrendResponse {
        private List<DailyPoint> createdPerDay;
        private List<DailyPoint> resolvedPerDay;
        private long totalCreated;
        private long totalResolved;
        private double resolutionRate;          // % résolution
        private Double avgResolutionTimeHours;
        private LocalDateTime from;
        private LocalDateTime to;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DailyPoint {
        private String date;
        private long count;
    }

    // ── Statistiques globales ────────────────────────────────────────────────

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class GlobalStatsResponse {
        private long totalIncidentsAllTime;
        private long incidentsLast24h;
        private long incidentsLast7days;
        private long incidentsLast30days;
        private long resolvedLast24h;
        private Double avgResolutionTimeHours;
        private Map<String, Long> byCategory;
        private Map<String, Long> byPriority;
        private Map<String, Long> byDepartment;
        private LocalDateTime generatedAt;
    }

    // ── Gamification ─────────────────────────────────────────────────────────

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class GamificationStats {
        private String userId;
        private int totalPoints;
        private String level;                       // BRONZE / SILVER / GOLD / PLATINUM
        private List<Badge> badges;
        private int incidentsReported;
        private int incidentsResolved;
        private int streak;                         // jours consécutifs d'activité
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class Badge {
        private String id;
        private String name;
        private String description;
        private String icon;
        private boolean earned;
        private LocalDateTime earnedAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class LeaderboardResponse {
        private List<LeaderboardEntry> entries;
        private LocalDateTime generatedAt;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class LeaderboardEntry {
        private int rank;
        private String userId;
        private String displayName;
        private int points;
        private String level;
        private int incidentsResolved;
    }
}
