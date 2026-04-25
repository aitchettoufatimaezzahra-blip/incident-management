package com.incidents.chatbot.service;

import com.incidents.chatbot.dto.ChatDto;
import com.incidents.chatbot.entity.ChatMessage;
import com.incidents.chatbot.entity.Conversation;
import com.incidents.chatbot.repository.ConversationRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ChatbotService {

    private final ConversationRepository conversationRepository;
    private final OpenAiClient openAiClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ── Prompt système pour le diagnostic d'incidents ────────────────────────
    private static final String SYSTEM_PROMPT = """
        Tu es un assistant expert en gestion des incidents informatiques pour une entreprise.
        Ton rôle est de :
        1. Diagnostiquer les problèmes techniques signalés par les utilisateurs
        2. Poser des questions pertinentes pour comprendre l'incident
        3. Proposer des solutions immédiates si possible
        4. Évaluer la priorité (LOW, MEDIUM, HIGH, CRITICAL) et la catégorie (NETWORK, SECURITY, APPLICATION, HARDWARE, DATABASE, OTHER)
        5. Suggérer la création d'un ticket d'incident si le problème est sérieux
        
        Quand tu identifies clairement un incident, réponds TOUJOURS avec ce format JSON à la fin de ton message :
        ###INCIDENT###
        {
          "shouldCreate": true/false,
          "title": "Titre court de l'incident",
          "description": "Description détaillée",
          "priority": "LOW|MEDIUM|HIGH|CRITICAL",
          "category": "NETWORK|SECURITY|APPLICATION|HARDWARE|DATABASE|OTHER",
          "suggestedActions": ["action1", "action2", "action3"]
        }
        ###END###
        
        Sois concis, professionnel et empathique. Réponds en français.
        """;

    public ChatDto.ConversationResponse startConversation(ChatDto.StartRequest request) {
        Conversation conversation = Conversation.builder()
                .userId(request.getUserId())
                .sessionTitle("Session du " + LocalDateTime.now().toString().substring(0, 16))
                .build();

        // Message système
        ChatMessage systemMsg = ChatMessage.builder()
                .conversation(conversation)
                .role(ChatMessage.MessageRole.SYSTEM)
                .content(SYSTEM_PROMPT)
                .build();
        conversation.getMessages().add(systemMsg);

        // Message initial de bienvenue
        String welcome = "Bonjour ! Je suis votre assistant de gestion des incidents. " +
                "Décrivez-moi votre problème et je vous aiderai à le diagnostiquer.";
        ChatMessage welcomeMsg = ChatMessage.builder()
                .conversation(conversation)
                .role(ChatMessage.MessageRole.ASSISTANT)
                .content(welcome)
                .build();
        conversation.getMessages().add(welcomeMsg);

        // Si message initial fourni, traiter immédiatement
        if (request.getInitialMessage() != null && !request.getInitialMessage().isBlank()) {
            ChatMessage userMsg = ChatMessage.builder()
                    .conversation(conversation)
                    .role(ChatMessage.MessageRole.USER)
                    .content(request.getInitialMessage())
                    .build();
            conversation.getMessages().add(userMsg);
        }

        Conversation saved = conversationRepository.save(conversation);
        log.info("Conversation démarrée: {} pour user: {}", saved.getId(), request.getUserId());
        return toConversationResponse(saved);
    }

    public ChatDto.MessageResponse sendMessage(ChatDto.MessageRequest request) {
        Conversation conversation = findConversation(request.getConversationId());

        // Ajouter message utilisateur
        ChatMessage userMessage = ChatMessage.builder()
                .conversation(conversation)
                .role(ChatMessage.MessageRole.USER)
                .content(request.getMessage())
                .build();
        conversation.getMessages().add(userMessage);

        // Construire historique pour OpenAI
        List<Map<String, String>> openAiMessages = buildOpenAiMessages(conversation);

        // Appel OpenAI
        String rawResponse = openAiClient.chat(openAiMessages);

        // Parser la réponse
        ParsedResponse parsed = parseAiResponse(rawResponse);

        // Sauvegarder réponse IA
        ChatMessage aiMessage = ChatMessage.builder()
                .conversation(conversation)
                .role(ChatMessage.MessageRole.ASSISTANT)
                .content(parsed.cleanText)
                .build();
        conversation.getMessages().add(aiMessage);

        conversationRepository.save(conversation);

        return ChatDto.MessageResponse.builder()
                .messageId(aiMessage.getId())
                .conversationId(conversation.getId())
                .userMessage(request.getMessage())
                .assistantReply(parsed.cleanText)
                .suggestedActions(parsed.suggestedActions)
                .incidentSuggested(parsed.shouldCreateIncident)
                .incidentSuggestion(parsed.incidentSuggestion)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public ChatDto.ConversationResponse getConversation(UUID conversationId) {
        return toConversationResponse(findConversation(conversationId));
    }

    public List<ChatDto.ConversationResponse> getUserConversations(UUID userId) {
        return conversationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toConversationResponse).collect(Collectors.toList());
    }

    public void closeConversation(UUID conversationId) {
        Conversation conv = findConversation(conversationId);
        conv.setStatus(Conversation.ConversationStatus.CLOSED);
        conv.setClosedAt(LocalDateTime.now());
        conversationRepository.save(conv);
    }

    public void markConvertedToIncident(UUID conversationId, UUID incidentId) {
        Conversation conv = findConversation(conversationId);
        conv.setStatus(Conversation.ConversationStatus.CONVERTED_TO_INCIDENT);
        conv.setIncidentId(incidentId);
        conversationRepository.save(conv);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private List<Map<String, String>> buildOpenAiMessages(Conversation conversation) {
        return conversation.getMessages().stream()
                .filter(m -> m.getRole() != ChatMessage.MessageRole.SYSTEM || conversation.getMessages().indexOf(m) == 0)
                .map(m -> Map.of(
                        "role", m.getRole().name().toLowerCase(),
                        "content", m.getContent()
                ))
                .collect(Collectors.toList());
    }

    private ParsedResponse parseAiResponse(String rawResponse) {
        ParsedResponse result = new ParsedResponse();
        result.cleanText = rawResponse;
        result.shouldCreateIncident = false;
        result.suggestedActions = new ArrayList<>();

        try {
            int startIdx = rawResponse.indexOf("###INCIDENT###");
            int endIdx = rawResponse.indexOf("###END###");

            if (startIdx != -1 && endIdx != -1) {
                result.cleanText = rawResponse.substring(0, startIdx).trim();
                String jsonStr = rawResponse.substring(startIdx + 14, endIdx).trim();
                JsonNode json = objectMapper.readTree(jsonStr);

                result.shouldCreateIncident = json.path("shouldCreate").asBoolean(false);

                if (result.shouldCreateIncident) {
                    result.incidentSuggestion = ChatDto.IncidentSuggestion.builder()
                            .title(json.path("title").asText())
                            .description(json.path("description").asText())
                            .priority(json.path("priority").asText("MEDIUM"))
                            .category(json.path("category").asText("OTHER"))
                            .build();
                }

                JsonNode actions = json.path("suggestedActions");
                if (actions.isArray()) {
                    actions.forEach(a -> result.suggestedActions.add(a.asText()));
                }
            }
        } catch (Exception e) {
            log.warn("Impossible de parser la réponse IA: {}", e.getMessage());
        }

        return result;
    }

    private Conversation findConversation(UUID id) {
        return conversationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Conversation non trouvée: " + id));
    }

    private ChatDto.ConversationResponse toConversationResponse(Conversation c) {
        List<ChatDto.MessageDto> messages = c.getMessages().stream()
                .filter(m -> m.getRole() != ChatMessage.MessageRole.SYSTEM)
                .map(m -> ChatDto.MessageDto.builder()
                        .id(m.getId())
                        .role(m.getRole())
                        .content(m.getContent())
                        .createdAt(m.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return ChatDto.ConversationResponse.builder()
                .id(c.getId())
                .userId(c.getUserId())
                .incidentId(c.getIncidentId())
                .sessionTitle(c.getSessionTitle())
                .status(c.getStatus())
                .messages(messages)
                .createdAt(c.getCreatedAt())
                .closedAt(c.getClosedAt())
                .build();
    }

    // ── Inner class helper ───────────────────────────────────────────────────
    private static class ParsedResponse {
        String cleanText;
        boolean shouldCreateIncident;
        ChatDto.IncidentSuggestion incidentSuggestion;
        List<String> suggestedActions;
    }
}
