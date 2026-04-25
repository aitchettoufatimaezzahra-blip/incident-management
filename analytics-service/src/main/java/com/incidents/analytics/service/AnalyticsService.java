package com.incidents.analytics.service;

import com.incidents.analytics.dto.AnalyticsDto;
import com.incidents.analytics.repository.AnalyticsEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

    private final AnalyticsEventRepository eventRepository;

    // ── Threat Radar ─────────────────────────────────────────────────────────

    public AnalyticsDto.ThreatRadarResponse getThreatRadar() {
        List<Object[]> byCategory = eventRepository.countByCategory();

        // Convertir en points radar avec score pondéré
        List<AnalyticsDto.RadarPoint> points = new ArrayList<>();
        Map<String, Integer> categoryWeights = Map.of(
            "SECURITY", 100, "DATABASE", 80, "NETWORK", 70,
            "HARDWARE", 50, "APPLICATION", 40, "OTHER", 20
        );

        long maxCount = byCategory.stream()
                .mapToLong(r -> ((Number) r[1]).longValue()).max().orElse(1L);

        List<String> topThreats = new ArrayList<>();
        int globalScore = 0;

        for (Object[] row : byCategory) {
            String category = String.valueOf(row[0]);
            long count = ((Number) row[1]).longValue();
            int weight = categoryWeights.getOrDefault(category, 20);
            double radarValue = (double) count / maxCount * weight;

            points.add(AnalyticsDto.RadarPoint.builder()
                    .axis(category)
                    .value(Math.round(radarValue * 10.0) / 10.0)
                    .count(count)
                    .build());

            globalScore += (int) radarValue;

            if (topThreats.size() < 3) topThreats.add(category);
        }

        int normalizedGlobal = Math.min(100, globalScore / Math.max(1, points.size()));
        String label = normalizedGlobal >= 75 ? "CRITIQUE"
                     : normalizedGlobal >= 50 ? "ÉLEVÉ"
                     : normalizedGlobal >= 25 ? "MODÉRÉ" : "FAIBLE";

        return AnalyticsDto.ThreatRadarResponse.builder()
                .points(points)
                .globalThreatLevel(normalizedGlobal)
                .globalThreatLabel(label)
                .topThreats(topThreats)
                .generatedAt(LocalDateTime.now())
                .build();
    }

    // ── Tendances ─────────────────────────────────────────────────────────────

    public AnalyticsDto.TrendResponse getTrends(int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);

        List<AnalyticsDto.DailyPoint> created = eventRepository.countCreatedPerDay(since)
                .stream().map(r -> AnalyticsDto.DailyPoint.builder()
                        .date(String.valueOf(r[0]))
                        .count(((Number) r[1]).longValue())
                        .build())
                .collect(Collectors.toList());

        List<AnalyticsDto.DailyPoint> resolved = eventRepository.countResolvedPerDay(since)
                .stream().map(r -> AnalyticsDto.DailyPoint.builder()
                        .date(String.valueOf(r[0]))
                        .count(((Number) r[1]).longValue())
                        .build())
                .collect(Collectors.toList());

        long totalCreated = created.stream().mapToLong(AnalyticsDto.DailyPoint::getCount).sum();
        long totalResolved = resolved.stream().mapToLong(AnalyticsDto.DailyPoint::getCount).sum();
        double resolutionRate = totalCreated > 0 ? (double) totalResolved / totalCreated * 100 : 0;

        Double avgMinutes = eventRepository.avgResolutionTime();
        Double avgHours = avgMinutes != null ? avgMinutes / 60.0 : null;

        return AnalyticsDto.TrendResponse.builder()
                .createdPerDay(created)
                .resolvedPerDay(resolved)
                .totalCreated(totalCreated)
                .totalResolved(totalResolved)
                .resolutionRate(Math.round(resolutionRate * 10.0) / 10.0)
                .avgResolutionTimeHours(avgHours != null ? Math.round(avgHours * 10.0) / 10.0 : null)
                .from(since)
                .to(LocalDateTime.now())
                .build();
    }

    // ── Statistiques globales ─────────────────────────────────────────────────

    public AnalyticsDto.GlobalStatsResponse getGlobalStats() {
        LocalDateTime now = LocalDateTime.now();

        Map<String, Long> byCategory = toMap(eventRepository.countByCategory());
        Map<String, Long> byPriority = toMap(eventRepository.countByPriority());
        Map<String, Long> byDept = toMap(eventRepository.countByDepartment());

        Double avgMin = eventRepository.avgResolutionTime();

        return AnalyticsDto.GlobalStatsResponse.builder()
                .totalIncidentsAllTime(eventRepository.countByEventTypeSince("INCIDENT_CREATED", LocalDateTime.MIN))
                .incidentsLast24h(eventRepository.countByEventTypeSince("INCIDENT_CREATED", now.minusHours(24)))
                .incidentsLast7days(eventRepository.countByEventTypeSince("INCIDENT_CREATED", now.minusDays(7)))
                .incidentsLast30days(eventRepository.countByEventTypeSince("INCIDENT_CREATED", now.minusDays(30)))
                .resolvedLast24h(eventRepository.countByEventTypeSince("INCIDENT_RESOLVED", now.minusHours(24)))
                .avgResolutionTimeHours(avgMin != null ? avgMin / 60.0 : null)
                .byCategory(byCategory)
                .byPriority(byPriority)
                .byDepartment(byDept)
                .generatedAt(now)
                .build();
    }

    // ── Gamification ──────────────────────────────────────────────────────────

    public AnalyticsDto.GamificationStats getGamificationStats(String userId) {
        // Calcul simplifié basé sur les events
        long reported = eventRepository.countByEventTypeSince("INCIDENT_CREATED", LocalDateTime.MIN);
        long resolved = eventRepository.countByEventTypeSince("INCIDENT_RESOLVED", LocalDateTime.MIN);

        int points = (int) (reported * 10 + resolved * 25);
        String level = points >= 500 ? "PLATINUM"
                     : points >= 200 ? "GOLD"
                     : points >= 75  ? "SILVER" : "BRONZE";

        List<AnalyticsDto.Badge> badges = buildBadges(reported, resolved, points);

        return AnalyticsDto.GamificationStats.builder()
                .userId(userId)
                .totalPoints(points)
                .level(level)
                .badges(badges)
                .incidentsReported((int) reported)
                .incidentsResolved((int) resolved)
                .streak(0)
                .build();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Map<String, Long> toMap(List<Object[]> rows) {
        return rows.stream().collect(Collectors.toMap(
                r -> String.valueOf(r[0]),
                r -> ((Number) r[1]).longValue(),
                (a, b) -> a,
                LinkedHashMap::new
        ));
    }

    private List<AnalyticsDto.Badge> buildBadges(long reported, long resolved, int points) {
        List<AnalyticsDto.Badge> badges = new ArrayList<>();

        badges.add(AnalyticsDto.Badge.builder()
                .id("FIRST_REPORT").name("Premier Signalement")
                .description("Signaler votre premier incident").icon("🎯")
                .earned(reported >= 1)
                .earnedAt(reported >= 1 ? LocalDateTime.now() : null).build());

        badges.add(AnalyticsDto.Badge.builder()
                .id("RESOLVER").name("Résolveur")
                .description("Résoudre 5 incidents").icon("🔧")
                .earned(resolved >= 5)
                .earnedAt(resolved >= 5 ? LocalDateTime.now() : null).build());

        badges.add(AnalyticsDto.Badge.builder()
                .id("EXPERT").name("Expert Incidents")
                .description("Atteindre 200 points").icon("⭐")
                .earned(points >= 200)
                .earnedAt(points >= 200 ? LocalDateTime.now() : null).build());

        badges.add(AnalyticsDto.Badge.builder()
                .id("GUARDIAN").name("Gardien du Système")
                .description("Résoudre 20 incidents").icon("🛡️")
                .earned(resolved >= 20)
                .earnedAt(resolved >= 20 ? LocalDateTime.now() : null).build());

        badges.add(AnalyticsDto.Badge.builder()
                .id("CHAMPION").name("Champion")
                .description("Atteindre le niveau Platinum").icon("🏆")
                .earned(points >= 500)
                .earnedAt(points >= 500 ? LocalDateTime.now() : null).build());

        return badges;
    }
}
