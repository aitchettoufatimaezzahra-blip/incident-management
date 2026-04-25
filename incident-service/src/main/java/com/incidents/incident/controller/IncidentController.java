package com.incidents.incident.controller;

import com.incidents.incident.dto.*;
import com.incidents.incident.service.IncidentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;

    @PostMapping
    public ResponseEntity<IncidentDto.Response> create(@Valid @RequestBody IncidentDto.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(incidentService.createIncident(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<IncidentDto.Response> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(incidentService.getIncidentById(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('SCOPE_ROLE_ADMIN','SCOPE_ROLE_TECH')")
    public ResponseEntity<List<IncidentDto.Summary>> getAll() {
        return ResponseEntity.ok(incidentService.getAllIncidents());
    }

    @GetMapping("/open")
    public ResponseEntity<List<IncidentDto.Summary>> getOpen() {
        return ResponseEntity.ok(incidentService.getOpenIncidents());
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<IncidentDto.Summary>> getByUser(@PathVariable UUID userId) {
        return ResponseEntity.ok(incidentService.getIncidentsByUser(userId));
    }

    @GetMapping("/tech/{techId}")
    @PreAuthorize("hasAnyAuthority('SCOPE_ROLE_ADMIN','SCOPE_ROLE_TECH')")
    public ResponseEntity<List<IncidentDto.Summary>> getByTech(@PathVariable UUID techId) {
        return ResponseEntity.ok(incidentService.getIncidentsByTech(techId));
    }

    @GetMapping("/high-risk")
    @PreAuthorize("hasAnyAuthority('SCOPE_ROLE_ADMIN','SCOPE_ROLE_TECH')")
    public ResponseEntity<List<IncidentDto.Summary>> getHighRisk(
            @RequestParam(defaultValue = "70") int minScore) {
        return ResponseEntity.ok(incidentService.getHighRiskIncidents(minScore));
    }

    @PutMapping("/{id}")
    public ResponseEntity<IncidentDto.Response> update(
            @PathVariable UUID id,
            @RequestBody IncidentDto.UpdateRequest request) {
        return ResponseEntity.ok(incidentService.updateIncident(id, request));
    }

    @PatchMapping("/{id}/assign/{techId}")
    @PreAuthorize("hasAnyAuthority('SCOPE_ROLE_ADMIN','SCOPE_ROLE_TECH')")
    public ResponseEntity<IncidentDto.Response> assign(
            @PathVariable UUID id, @PathVariable UUID techId) {
        return ResponseEntity.ok(incidentService.assignIncident(id, techId));
    }

    @PatchMapping("/{id}/resolve")
    @PreAuthorize("hasAnyAuthority('SCOPE_ROLE_ADMIN','SCOPE_ROLE_TECH')")
    public ResponseEntity<IncidentDto.Response> resolve(
            @PathVariable UUID id,
            @RequestParam String resolution) {
        return ResponseEntity.ok(incidentService.resolveIncident(id, resolution));
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<CommentDto.Response> addComment(
            @PathVariable UUID id,
            @RequestBody CommentDto.Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(incidentService.addComment(id, request));
    }

    @PostMapping("/{id}/attachments")
    public ResponseEntity<AttachmentDto.Response> uploadAttachment(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file,
            @RequestParam UUID userId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(incidentService.uploadAttachment(id, file, userId));
    }
}
