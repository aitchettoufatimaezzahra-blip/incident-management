package com.incidents.chatbot.controller;

import com.incidents.chatbot.dto.ChatDto;
import com.incidents.chatbot.service.ChatbotService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatbotController {

    private final ChatbotService chatbotService;

    /** Démarrer une nouvelle conversation */
    @PostMapping("/start")
    public ResponseEntity<ChatDto.ConversationResponse> start(@RequestBody ChatDto.StartRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chatbotService.startConversation(request));
    }

    /** Envoyer un message dans une conversation existante */
    @PostMapping("/message")
    public ResponseEntity<ChatDto.MessageResponse> sendMessage(@RequestBody ChatDto.MessageRequest request) {
        return ResponseEntity.ok(chatbotService.sendMessage(request));
    }

    /** Récupérer une conversation */
    @GetMapping("/conversations/{id}")
    public ResponseEntity<ChatDto.ConversationResponse> getConversation(@PathVariable UUID id) {
        return ResponseEntity.ok(chatbotService.getConversation(id));
    }

    /** Récupérer toutes les conversations d'un utilisateur */
    @GetMapping("/conversations/user/{userId}")
    public ResponseEntity<List<ChatDto.ConversationResponse>> getUserConversations(@PathVariable UUID userId) {
        return ResponseEntity.ok(chatbotService.getUserConversations(userId));
    }

    /** Fermer une conversation */
    @PatchMapping("/conversations/{id}/close")
    public ResponseEntity<Void> close(@PathVariable UUID id) {
        chatbotService.closeConversation(id);
        return ResponseEntity.noContent().build();
    }

    /** Marquer comme convertie en incident */
    @PatchMapping("/conversations/{id}/convert")
    public ResponseEntity<Void> convert(@PathVariable UUID id, @RequestParam UUID incidentId) {
        chatbotService.markConvertedToIncident(id, incidentId);
        return ResponseEntity.noContent().build();
    }
}
