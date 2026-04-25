package com.incidents.risk.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incidents.risk.dto.RiskDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RiskAnalysisService {

    private final RiskScoreEngine scoreEngine;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${incident-service.url:http://localhost:8082}")
    private String incidentServiceUrl;

    public RiskDto.ScoreResponse calculateRiskScore(RiskDto.ScoreRequest request) {
        return scoreEngine.calculate(request);
    }

    public RiskDto.SimilarityResponse findSimilarIncident(RiskDto.SimilarityRequest request) {
        try {
            // Récupérer les incidents similaires par catégorie depuis le service incidents
            String url = incidentServiceUrl + "/api/incidents?category=" + request.getCategory();
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            JsonNode incidents = objectMapper.readTree(response.getBody());

            double bestScore = 0.0;
            String bestId = null;
            String bestTitle = null;
            String searchText = request.getTitle() + " " + request.getDescription();

            if (incidents.isArray()) {
                for (JsonNode incident : incidents) {
                    String id = incident.path("id").asText();
                    if (id.equals(request.getIncidentId().toString())) continue;

                    String candidateText = incident.path("title").asText() + " " + incident.path("description").asText();
                    double similarity = scoreEngine.computeSimilarity(searchText, candidateText);

                    if (similarity > bestScore) {
                        bestScore = similarity;
                        bestId = id;
                        bestTitle = incident.path("title").asText();
                    }
                }
            }

            String matchReason = bestScore > 0.5 ? "Forte similarité sémantique"
                    : bestScore > 0.3 ? "Catégorie et mots-clés similaires"
                    : "Même catégorie d'incident";

            return RiskDto.SimilarityResponse.builder()
                    .incidentId(request.getIncidentId())
                    .similarIncidentId(bestId != null ? UUID.fromString(bestId) : null)
                    .similarityScore(Math.round(bestScore * 100.0) / 100.0)
                    .similarTitle(bestTitle)
                    .matchReason(matchReason)
                    .build();

        } catch (Exception e) {
            log.error("Erreur calcul similarité: {}", e.getMessage());
            return RiskDto.SimilarityResponse.builder()
                    .incidentId(request.getIncidentId())
                    .similarityScore(0.0)
                    .matchReason("Calcul indisponible")
                    .build();
        }
    }

    public RiskDto.DashboardResponse getDashboard() {
        try {
            String url = incidentServiceUrl + "/api/incidents";
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            JsonNode incidents = objectMapper.readTree(response.getBody());

            int total = 0, critical = 0, high = 0, medium = 0, low = 0;
            int totalScore = 0, scoreCount = 0;
            Map<String, List<Integer>> byCategory = new HashMap<>();

            if (incidents.isArray()) {
                for (JsonNode inc : incidents) {
                    String status = inc.path("status").asText();
                    if ("RESOLVED".equals(status) || "CLOSED".equals(status)) continue;

                    total++;
                    int risk = inc.path("riskScore").asInt(0);
                    if (risk > 0) { totalScore += risk; scoreCount++; }

                    String priority = inc.path("priority").asText();
                    switch (priority) {
                        case "CRITICAL" -> critical++;
                        case "HIGH"     -> high++;
                        case "MEDIUM"   -> medium++;
                        default         -> low++;
                    }

                    String cat = inc.path("category").asText("OTHER");
                    byCategory.computeIfAbsent(cat, k -> new ArrayList<>()).add(risk);
                }
            }

            List<RiskDto.CategoryStat> catStats = byCategory.entrySet().stream()
                    .map(e -> RiskDto.CategoryStat.builder()
                            .category(e.getKey())
                            .count(e.getValue().size())
                            .avgRiskScore(e.getValue().stream().mapToInt(i -> i).average().orElse(0))
                            .build())
                    .collect(Collectors.toList());

            return RiskDto.DashboardResponse.builder()
                    .totalOpenIncidents(total)
                    .criticalCount(critical)
                    .highCount(high)
                    .mediumCount(medium)
                    .lowCount(low)
                    .averageRiskScore(scoreCount > 0 ? (double) totalScore / scoreCount : 0)
                    .byCategory(catStats)
                    .generatedAt(LocalDateTime.now())
                    .build();

        } catch (Exception e) {
            log.error("Erreur dashboard: {}", e.getMessage());
            return RiskDto.DashboardResponse.builder().generatedAt(LocalDateTime.now()).build();
        }
    }
}
