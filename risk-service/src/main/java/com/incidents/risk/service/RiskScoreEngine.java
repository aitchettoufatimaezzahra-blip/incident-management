package com.incidents.risk.service;

import com.incidents.risk.dto.RiskDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class RiskScoreEngine {

    /**
     * Calcule le Risk Score (0–100) selon des règles métier.
     * Formule : priorité (40%) + catégorie (30%) + charge dept (20%) + mots-clés (10%)
     */
    public RiskDto.ScoreResponse calculate(RiskDto.ScoreRequest request) {
        List<String> factors = new ArrayList<>();
        int score = 0;

        // ── 1. Score de priorité (max 40 pts) ──────────────────────────────
        int priorityScore = switch (request.getPriority().toUpperCase()) {
            case "CRITICAL" -> { factors.add("Priorité CRITIQUE (+40)"); yield 40; }
            case "HIGH"     -> { factors.add("Priorité HAUTE (+30)");    yield 30; }
            case "MEDIUM"   -> { factors.add("Priorité MOYENNE (+20)");  yield 20; }
            default         -> { factors.add("Priorité BASSE (+5)");     yield 5;  }
        };
        score += priorityScore;

        // ── 2. Score de catégorie (max 30 pts) ─────────────────────────────
        int categoryScore = switch (request.getCategory().toUpperCase()) {
            case "SECURITY"  -> { factors.add("Catégorie SÉCURITÉ (haut risque +30)"); yield 30; }
            case "DATABASE"  -> { factors.add("Catégorie BASE DE DONNÉES (+25)");      yield 25; }
            case "NETWORK"   -> { factors.add("Catégorie RÉSEAU (+20)");               yield 20; }
            case "HARDWARE"  -> { factors.add("Catégorie MATÉRIEL (+15)");             yield 15; }
            case "APPLICATION"->{ factors.add("Catégorie APPLICATION (+10)");          yield 10; }
            default          -> { factors.add("Catégorie AUTRE (+5)");                 yield 5;  }
        };
        score += categoryScore;

        // ── 3. Charge du département (max 20 pts) ──────────────────────────
        int deptLoad = request.getOpenIncidentsByDepartment();
        int deptScore;
        if (deptLoad > 10) {
            deptScore = 20;
            factors.add("Charge département très élevée (" + deptLoad + " incidents ouverts, +20)");
        } else if (deptLoad > 5) {
            deptScore = 12;
            factors.add("Charge département élevée (" + deptLoad + " incidents, +12)");
        } else if (deptLoad > 2) {
            deptScore = 6;
            factors.add("Charge département modérée (" + deptLoad + " incidents, +6)");
        } else {
            deptScore = 2;
            factors.add("Charge département faible (" + deptLoad + " incidents, +2)");
        }
        score += deptScore;

        // ── 4. Mots-clés critiques dans la description (max 10 pts) ────────
        if (request.getDescription() != null) {
            String desc = request.getDescription().toLowerCase();
            List<String> criticalKeywords = List.of(
                "hack", "breach", "violation", "data loss", "perte de données",
                "ransomware", "virus", "intrusion", "corruption", "crash", "panne totale"
            );
            long matchCount = criticalKeywords.stream().filter(desc::contains).count();
            if (matchCount > 0) {
                int kwScore = (int) Math.min(10, matchCount * 4);
                score += kwScore;
                factors.add("Mots-clés critiques détectés (" + matchCount + " occurrences, +" + kwScore + ")");
            }
        }

        // ── Cap à 100 ───────────────────────────────────────────────────────
        score = Math.min(100, score);

        String level = scoreToLevel(score);
        log.info("Risk Score calculé: {} ({}) pour incident: {}", score, level, request.getIncidentId());

        return RiskDto.ScoreResponse.builder()
                .incidentId(request.getIncidentId())
                .score(score)
                .level(level)
                .factors(factors)
                .calculatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * Calcule la similarité entre deux incidents via une heuristique sur les mots-clés.
     */
    public double computeSimilarity(String text1, String text2) {
        if (text1 == null || text2 == null) return 0.0;

        Set<String> tokens1 = tokenize(text1);
        Set<String> tokens2 = tokenize(text2);

        // Jaccard similarity
        Set<String> intersection = new HashSet<>(tokens1);
        intersection.retainAll(tokens2);

        Set<String> union = new HashSet<>(tokens1);
        union.addAll(tokens2);

        if (union.isEmpty()) return 0.0;
        return (double) intersection.size() / union.size();
    }

    private Set<String> tokenize(String text) {
        // Stop words FR/EN basiques
        Set<String> stopWords = Set.of("le","la","les","de","du","un","une","des",
                "et","en","est","the","a","an","of","to","is","in","it","for");
        Set<String> tokens = new HashSet<>();
        for (String word : text.toLowerCase().split("[\\s\\W]+")) {
            if (word.length() > 2 && !stopWords.contains(word)) {
                tokens.add(word);
            }
        }
        return tokens;
    }

    private String scoreToLevel(int score) {
        if (score >= 80) return "CRITICAL";
        if (score >= 60) return "HIGH";
        if (score >= 35) return "MEDIUM";
        return "LOW";
    }
}
