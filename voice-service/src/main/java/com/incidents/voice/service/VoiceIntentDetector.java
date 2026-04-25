package com.incidents.voice.service;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Détecte l'intention de la commande vocale par règles (fallback ML).
 */
@Service
public class VoiceIntentDetector {

    private static final Map<String, List<String>> INTENT_KEYWORDS = Map.of(
        "CREATE_INCIDENT", List.of(
            "créer", "signaler", "ouvrir", "nouveau", "incident", "problème", "panne",
            "bug", "erreur", "dysfonctionnement", "créez", "signalez", "report"
        ),
        "SEARCH", List.of(
            "chercher", "trouver", "rechercher", "lister", "afficher", "voir", "montrer",
            "quels", "quelles", "liste", "statut", "état", "search", "find", "show"
        ),
        "DIAGNOSE", List.of(
            "diagnostiquer", "analyser", "pourquoi", "cause", "raison", "résoudre",
            "aide", "aider", "solution", "expliquer", "comment", "diagnose", "analyze"
        ),
        "ASSIGN", List.of(
            "assigner", "affecter", "attribuer", "escalader", "transférer", "assign"
        ),
        "STATUS", List.of(
            "résolu", "fermer", "clore", "terminé", "résoudre", "fermer", "close", "resolve"
        )
    );

    public String detectIntent(String text) {
        if (text == null || text.isBlank()) return "UNKNOWN";

        String lower = text.toLowerCase();
        int bestScore = 0;
        String bestIntent = "DIAGNOSE"; // Défaut intelligent

        for (Map.Entry<String, List<String>> entry : INTENT_KEYWORDS.entrySet()) {
            int score = 0;
            for (String keyword : entry.getValue()) {
                if (lower.contains(keyword)) score++;
            }
            if (score > bestScore) {
                bestScore = score;
                bestIntent = entry.getKey();
            }
        }

        return bestScore > 0 ? bestIntent : "DIAGNOSE";
    }
}
