package com.incidents.risk.service;

import com.incidents.risk.dto.RiskDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Tests RiskScoreEngine")
class RiskScoreEngineTest {

    private RiskScoreEngine engine;

    @BeforeEach
    void setUp() {
        engine = new RiskScoreEngine();
    }

    @Test
    @DisplayName("Incident CRITICAL + SECURITY = score très élevé")
    void calculate_CriticalSecurity_HighScore() {
        RiskDto.ScoreRequest request = RiskDto.ScoreRequest.builder()
                .incidentId(UUID.randomUUID())
                .priority("CRITICAL")
                .category("SECURITY")
                .status("OPEN")
                .description("Intrusion détectée sur le serveur principal")
                .openIncidentsByDepartment(8)
                .build();

        RiskDto.ScoreResponse response = engine.calculate(request);

        assertThat(response.getScore()).isGreaterThanOrEqualTo(80);
        assertThat(response.getLevel()).isEqualTo("CRITICAL");
        assertThat(response.getFactors()).isNotEmpty();
        assertThat(response.getCalculatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Incident LOW + OTHER = score faible")
    void calculate_LowOther_LowScore() {
        RiskDto.ScoreRequest request = RiskDto.ScoreRequest.builder()
                .incidentId(UUID.randomUUID())
                .priority("LOW")
                .category("OTHER")
                .status("OPEN")
                .description("Demande d'information générale")
                .openIncidentsByDepartment(1)
                .build();

        RiskDto.ScoreResponse response = engine.calculate(request);

        assertThat(response.getScore()).isLessThan(35);
        assertThat(response.getLevel()).isEqualTo("LOW");
    }

    @ParameterizedTest
    @DisplayName("Niveaux de score corrects")
    @CsvSource({
        "CRITICAL, SECURITY, 8, CRITICAL",
        "HIGH,     NETWORK,  5, HIGH",
        "MEDIUM,   APPLICATION, 2, MEDIUM",
        "LOW,      OTHER,    0, LOW"
    })
    void calculate_ScoreLevels(String priority, String category, int deptLoad, String expectedLevel) {
        RiskDto.ScoreRequest request = RiskDto.ScoreRequest.builder()
                .incidentId(UUID.randomUUID())
                .priority(priority)
                .category(category)
                .status("OPEN")
                .description("Test")
                .openIncidentsByDepartment(deptLoad)
                .build();

        RiskDto.ScoreResponse response = engine.calculate(request);

        assertThat(response.getLevel()).isEqualTo(expectedLevel);
        assertThat(response.getScore()).isBetween(0, 100);
    }

    @Test
    @DisplayName("Mots-clés critiques augmentent le score")
    void calculate_CriticalKeywords_IncreasesScore() {
        RiskDto.ScoreRequest withKeyword = RiskDto.ScoreRequest.builder()
                .incidentId(UUID.randomUUID())
                .priority("MEDIUM")
                .category("SECURITY")
                .status("OPEN")
                .description("Attaque ransomware détectée avec corruption des données")
                .openIncidentsByDepartment(2)
                .build();

        RiskDto.ScoreRequest withoutKeyword = RiskDto.ScoreRequest.builder()
                .incidentId(UUID.randomUUID())
                .priority("MEDIUM")
                .category("SECURITY")
                .status("OPEN")
                .description("Problème de connexion normal")
                .openIncidentsByDepartment(2)
                .build();

        int scoreWith = engine.calculate(withKeyword).getScore();
        int scoreWithout = engine.calculate(withoutKeyword).getScore();

        assertThat(scoreWith).isGreaterThan(scoreWithout);
    }

    @Test
    @DisplayName("Score ne dépasse jamais 100")
    void calculate_ScoreNeverExceeds100() {
        RiskDto.ScoreRequest request = RiskDto.ScoreRequest.builder()
                .incidentId(UUID.randomUUID())
                .priority("CRITICAL")
                .category("SECURITY")
                .status("OPEN")
                .description("hack breach ransomware virus intrusion corruption crash data loss")
                .openIncidentsByDepartment(20)
                .build();

        RiskDto.ScoreResponse response = engine.calculate(request);
        assertThat(response.getScore()).isLessThanOrEqualTo(100);
    }

    @Test
    @DisplayName("Similarité - textes identiques = score 1.0")
    void computeSimilarity_IdenticalTexts_Returns1() {
        String text = "Le serveur de base de données ne répond plus depuis ce matin";
        double score = engine.computeSimilarity(text, text);
        assertThat(score).isEqualTo(1.0);
    }

    @Test
    @DisplayName("Similarité - textes différents = score faible")
    void computeSimilarity_DifferentTexts_LowScore() {
        String text1 = "problème réseau connexion internet";
        String text2 = "imprimante bureau papier bloqué";
        double score = engine.computeSimilarity(text1, text2);
        assertThat(score).isLessThan(0.3);
    }

    @Test
    @DisplayName("Similarité - textes null = score 0")
    void computeSimilarity_NullTexts_ReturnsZero() {
        assertThat(engine.computeSimilarity(null, "texte")).isEqualTo(0.0);
        assertThat(engine.computeSimilarity("texte", null)).isEqualTo(0.0);
    }
}
