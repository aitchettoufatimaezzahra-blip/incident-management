package com.incidents.voice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.incidents.voice.dto.VoiceDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class VoiceCommandService {

    private final WhisperTranscriptionService transcriptionService;
    private final VoiceIntentDetector intentDetector;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${chatbot-service.url:http://localhost:8083}")
    private String chatbotServiceUrl;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    /**
     * Pipeline complet : audio → texte → intention → chatbot IA → réponse
     */
    public VoiceDto.VoiceCommandResponse processVoiceCommand(
            MultipartFile audioFile,
            UUID userId,
            UUID conversationId) {

        // ── Étape 1 : Transcription Whisper ──────────────────────────────────
        VoiceDto.TranscriptionResponse transcription = transcriptionService.transcribe(audioFile);
        String transcribedText = transcription.getTranscribedText();

        if (transcribedText.isBlank()) {
            return VoiceDto.VoiceCommandResponse.builder()
                    .transcribedText("")
                    .intent("UNKNOWN")
                    .chatbotReply("Je n'ai pas pu comprendre votre message vocal. Veuillez réessayer ou utiliser le texte.")
                    .incidentSuggested(false)
                    .processedAt(LocalDateTime.now())
                    .build();
        }

        log.info("Texte transcrit: '{}'", transcribedText);

        // ── Étape 2 : Détection d'intention ───────────────────────────────────
        String intent = intentDetector.detectIntent(transcribedText);
        log.info("Intention détectée: {}", intent);

        // ── Étape 3 : Transmission au Chatbot ─────────────────────────────────
        UUID activeConversationId = conversationId;
        String chatbotReply = "";
        boolean incidentSuggested = false;

        try {
            // Démarrer une nouvelle conversation si nécessaire
            if (activeConversationId == null) {
                activeConversationId = startNewConversation(userId);
            }

            // Envoyer le texte transcrit au chatbot
            JsonNode chatResponse = sendToChatbot(activeConversationId, userId, transcribedText);
            chatbotReply = chatResponse.path("assistantReply").asText("Je traite votre demande...");
            incidentSuggested = chatResponse.path("incidentSuggested").asBoolean(false);

        } catch (Exception e) {
            log.error("Erreur communication chatbot: {}", e.getMessage());
            chatbotReply = generateFallbackReply(intent, transcribedText);
        }

        return VoiceDto.VoiceCommandResponse.builder()
                .transcribedText(transcribedText)
                .intent(intent)
                .chatbotReply(chatbotReply)
                .conversationId(activeConversationId)
                .incidentSuggested(incidentSuggested)
                .processedAt(LocalDateTime.now())
                .build();
    }

    /**
     * Transcription seule (sans chatbot)
     */
    public VoiceDto.TranscriptionResponse transcribeOnly(MultipartFile audioFile) {
        return transcriptionService.transcribe(audioFile);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private UUID startNewConversation(UUID userId) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("userId", userId.toString());
        body.put("initialMessage", "");

        Request request = new Request.Builder()
                .url(chatbotServiceUrl + "/api/chat/start")
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                        objectMapper.writeValueAsString(body),
                        MediaType.parse("application/json")
                ))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            JsonNode json = objectMapper.readTree(response.body().string());
            return UUID.fromString(json.path("id").asText());
        }
    }

    private JsonNode sendToChatbot(UUID conversationId, UUID userId, String message) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("conversationId", conversationId.toString());
        body.put("userId", userId.toString());
        body.put("message", message);

        Request request = new Request.Builder()
                .url(chatbotServiceUrl + "/api/chat/message")
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                        objectMapper.writeValueAsString(body),
                        MediaType.parse("application/json")
                ))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            return objectMapper.readTree(response.body().string());
        }
    }

    private String generateFallbackReply(String intent, String text) {
        return switch (intent) {
            case "CREATE_INCIDENT" ->
                "J'ai bien compris votre demande : \"" + text + "\". " +
                "Je vais créer un incident pour vous. Pouvez-vous préciser le département concerné ?";
            case "SEARCH" ->
                "Vous souhaitez rechercher des informations sur : \"" + text + "\". " +
                "Je consulte la base des incidents...";
            case "DIAGNOSE" ->
                "Je diagnostique votre problème : \"" + text + "\". " +
                "Pouvez-vous me donner plus de détails sur quand cela a commencé ?";
            default ->
                "J'ai bien reçu votre message : \"" + text + "\". " +
                "Comment puis-je vous aider davantage ?";
        };
    }
}
