package com.incidents.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/users")
    public ResponseEntity<Map<String, String>> usersFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                    "error", "Service Utilisateur temporairement indisponible",
                    "message", "Veuillez réessayer dans quelques instants",
                    "status", "503"
                ));
    }

    @GetMapping("/incidents")
    public ResponseEntity<Map<String, String>> incidentsFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                    "error", "Service Incidents temporairement indisponible",
                    "message", "Veuillez réessayer dans quelques instants",
                    "status", "503"
                ));
    }

    @GetMapping("/chat")
    public ResponseEntity<Map<String, String>> chatFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                    "error", "Service Chatbot temporairement indisponible",
                    "message", "Le service IA est momentanément hors ligne. Veuillez créer un incident manuellement.",
                    "status", "503"
                ));
    }
}
