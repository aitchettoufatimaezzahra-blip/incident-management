package com.incidents.voice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incidents.voice.dto.VoiceDto;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class WhisperTranscriptionService {

    @Value("${openai.api-key}")
    private String apiKey;

    @Value("${openai.whisper-model:whisper-1}")
    private String whisperModel;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Transcrit un fichier audio via l'API Whisper d'OpenAI.
     * Formats supportés : mp3, mp4, mpeg, mpga, m4a, wav, webm
     */
    public VoiceDto.TranscriptionResponse transcribe(MultipartFile audioFile) {
        long startTime = System.currentTimeMillis();

        try {
            // Construire la requête multipart pour Whisper
            RequestBody requestBody = new MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart(
                            "file",
                            audioFile.getOriginalFilename(),
                            RequestBody.create(
                                    audioFile.getBytes(),
                                    MediaType.parse(audioFile.getContentType())
                            )
                    )
                    .addFormDataPart("model", whisperModel)
                    .addFormDataPart("language", "fr")
                    .addFormDataPart("response_format", "verbose_json")
                    .build();

            Request request = new Request.Builder()
                    .url("https://api.openai.com/v1/audio/transcriptions")
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .post(requestBody)
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                long duration = System.currentTimeMillis() - startTime;

                if (!response.isSuccessful()) {
                    log.error("Whisper API error: {} - {}", response.code(), response.message());
                    return fallbackTranscription(duration);
                }

                String body = response.body().string();
                JsonNode json = objectMapper.readTree(body);

                String text = json.path("text").asText("").trim();
                String language = json.path("language").asText("fr");
                double confidence = extractConfidence(json);

                log.info("Transcription réussie: {} mots en {}ms", text.split("\\s+").length, duration);

                return VoiceDto.TranscriptionResponse.builder()
                        .transcribedText(text)
                        .language(language)
                        .confidence(confidence)
                        .durationMs(duration)
                        .build();
            }

        } catch (Exception e) {
            log.error("Erreur transcription audio: {}", e.getMessage());
            return fallbackTranscription(System.currentTimeMillis() - startTime);
        }
    }

    private double extractConfidence(JsonNode json) {
        // Calculer la confiance moyenne des segments
        JsonNode segments = json.path("segments");
        if (segments.isArray() && segments.size() > 0) {
            double totalConfidence = 0;
            for (JsonNode segment : segments) {
                // avg_logprob est négatif dans Whisper, on le convertit en score 0-1
                double logProb = segment.path("avg_logprob").asDouble(-0.5);
                totalConfidence += Math.exp(logProb);
            }
            return Math.round((totalConfidence / segments.size()) * 100.0) / 100.0;
        }
        return 0.85; // Confiance par défaut
    }

    private VoiceDto.TranscriptionResponse fallbackTranscription(long duration) {
        return VoiceDto.TranscriptionResponse.builder()
                .transcribedText("")
                .language("fr")
                .confidence(0.0)
                .durationMs(duration)
                .build();
    }
}
