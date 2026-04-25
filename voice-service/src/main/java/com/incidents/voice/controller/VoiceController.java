package com.incidents.voice.controller;

import com.incidents.voice.dto.VoiceDto;
import com.incidents.voice.service.VoiceCommandService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/voice")
@RequiredArgsConstructor
public class VoiceController {

    private final VoiceCommandService voiceCommandService;

    /**
     * Pipeline complet : audio → texte → IA → réponse
     * Utilisé par le frontend pour la commande vocale
     */
    @PostMapping("/command")
    public ResponseEntity<VoiceDto.VoiceCommandResponse> processCommand(
            @RequestParam("audio") MultipartFile audioFile,
            @RequestParam UUID userId,
            @RequestParam(required = false) UUID conversationId) {
        return ResponseEntity.ok(
                voiceCommandService.processVoiceCommand(audioFile, userId, conversationId)
        );
    }

    /**
     * Transcription seule (sans IA) - pour le frontend Speech-to-Text
     */
    @PostMapping("/transcribe")
    public ResponseEntity<VoiceDto.TranscriptionResponse> transcribe(
            @RequestParam("audio") MultipartFile audioFile) {
        return ResponseEntity.ok(voiceCommandService.transcribeOnly(audioFile));
    }
}
