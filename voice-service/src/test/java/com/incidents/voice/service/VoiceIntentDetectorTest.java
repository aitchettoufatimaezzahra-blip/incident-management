package com.incidents.voice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Tests VoiceIntentDetector")
class VoiceIntentDetectorTest {

    private VoiceIntentDetector detector;

    @BeforeEach
    void setUp() {
        detector = new VoiceIntentDetector();
    }

    @ParameterizedTest
    @DisplayName("Détection des intentions vocales")
    @CsvSource({
        "Je veux créer un nouvel incident, CREATE_INCIDENT",
        "Signaler un problème réseau, CREATE_INCIDENT",
        "Ouvrir un ticket pour une panne, CREATE_INCIDENT",
        "Chercher les incidents en cours, SEARCH",
        "Afficher la liste des incidents, SEARCH",
        "Pourquoi mon application ne fonctionne pas, DIAGNOSE",
        "Aide-moi à diagnostiquer ce bug, DIAGNOSE",
        "Assigner cet incident au technicien, ASSIGN",
        "L'incident est résolu, STATUS"
    })
    void detectIntent_VariousInputs(String text, String expectedIntent) {
        String intent = detector.detectIntent(text);
        assertThat(intent).isEqualTo(expectedIntent);
    }

    @ParameterizedTest
    @DisplayName("Textes vides ou null retournent UNKNOWN ou DIAGNOSE")
    @CsvSource({"'', DIAGNOSE", "' ', DIAGNOSE"})
    void detectIntent_EmptyText(String text, String expected) {
        String result = detector.detectIntent(text.trim());
        assertThat(result).isIn("UNKNOWN", "DIAGNOSE");
    }
}
