package com.incidents.analytics.controller;

import com.incidents.analytics.dto.AnalyticsDto;
import com.incidents.analytics.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    /** Radar des menaces par catégorie */
    @GetMapping("/radar")
    public ResponseEntity<AnalyticsDto.ThreatRadarResponse> getThreatRadar() {
        return ResponseEntity.ok(analyticsService.getThreatRadar());
    }

    /** Tendances créations/résolutions sur N jours */
    @GetMapping("/trends")
    public ResponseEntity<AnalyticsDto.TrendResponse> getTrends(
            @RequestParam(defaultValue = "30") int days) {
        return ResponseEntity.ok(analyticsService.getTrends(days));
    }

    /** Statistiques globales */
    @GetMapping("/stats")
    public ResponseEntity<AnalyticsDto.GlobalStatsResponse> getStats() {
        return ResponseEntity.ok(analyticsService.getGlobalStats());
    }

    /** Gamification d'un utilisateur */
    @GetMapping("/gamification/{userId}")
    public ResponseEntity<AnalyticsDto.GamificationStats> getGamification(
            @PathVariable String userId) {
        return ResponseEntity.ok(analyticsService.getGamificationStats(userId));
    }
}
