package com.incidents.incident.service;

import com.incidents.incident.dto.*;
import com.incidents.incident.entity.*;
import com.incidents.incident.messaging.IncidentEventPublisher;
import com.incidents.incident.repository.IncidentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class IncidentService {

    private final IncidentRepository incidentRepository;
    private final MinioStorageService storageService;
    private final IncidentEventPublisher eventPublisher;

    public IncidentDto.Response createIncident(IncidentDto.CreateRequest request) {
        Incident incident = Incident.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .priority(request.getPriority())
                .category(request.getCategory())
                .department(request.getDepartment())
                .reportedBy(request.getReportedBy())
                .status(Incident.IncidentStatus.OPEN)
                .build();

        Incident saved = incidentRepository.save(incident);
        log.info("Incident créé: {}", saved.getId());
        eventPublisher.publishIncidentCreated(saved);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public IncidentDto.Response getIncidentById(UUID id) {
        return toResponse(findById(id));
    }

    @Transactional(readOnly = true)
    public List<IncidentDto.Summary> getAllIncidents() {
        return incidentRepository.findAll().stream()
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<IncidentDto.Summary> getIncidentsByUser(UUID userId) {
        return incidentRepository.findByReportedBy(userId).stream()
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<IncidentDto.Summary> getIncidentsByTech(UUID techId) {
        return incidentRepository.findByAssignedTo(techId).stream()
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<IncidentDto.Summary> getOpenIncidents() {
        return incidentRepository.findOpenIncidentsByPriority().stream()
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<IncidentDto.Summary> getHighRiskIncidents(int minScore) {
        return incidentRepository.findHighRiskIncidents(minScore).stream()
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    public IncidentDto.Response updateIncident(UUID id, IncidentDto.UpdateRequest request) {
        Incident incident = findById(id);

        if (request.getTitle() != null) incident.setTitle(request.getTitle());
        if (request.getDescription() != null) incident.setDescription(request.getDescription());
        if (request.getPriority() != null) incident.setPriority(request.getPriority());
        if (request.getCategory() != null) incident.setCategory(request.getCategory());
        if (request.getStatus() != null) {
            incident.setStatus(request.getStatus());
            if (request.getStatus() == Incident.IncidentStatus.RESOLVED) {
                incident.setResolvedAt(LocalDateTime.now());
            }
        }
        if (request.getAssignedTo() != null) incident.setAssignedTo(request.getAssignedTo());
        if (request.getAiDiagnosis() != null) incident.setAiDiagnosis(request.getAiDiagnosis());
        if (request.getRiskScore() != null) incident.setRiskScore(request.getRiskScore());
        if (request.getSimilarIncidentId() != null) incident.setSimilarIncidentId(request.getSimilarIncidentId());
        if (request.getSimilarityScore() != null) incident.setSimilarityScore(request.getSimilarityScore());

        Incident updated = incidentRepository.save(incident);
        log.info("Incident mis à jour: {}", updated.getId());
        eventPublisher.publishIncidentUpdated(updated);
        return toResponse(updated);
    }

    public IncidentDto.Response assignIncident(UUID incidentId, UUID techId) {
        Incident incident = findById(incidentId);
        incident.setAssignedTo(techId);
        incident.setStatus(Incident.IncidentStatus.IN_PROGRESS);
        return toResponse(incidentRepository.save(incident));
    }

    public IncidentDto.Response resolveIncident(UUID incidentId, String resolution) {
        Incident incident = findById(incidentId);
        incident.setStatus(Incident.IncidentStatus.RESOLVED);
        incident.setResolvedAt(LocalDateTime.now());

        Comment resolutionComment = Comment.builder()
                .incident(incident)
                .authorId(incident.getAssignedTo())
                .authorName("Technicien")
                .content(resolution)
                .type(Comment.CommentType.SYSTEM)
                .build();
        incident.getComments().add(resolutionComment);

        Incident resolved = incidentRepository.save(incident);
        eventPublisher.publishIncidentResolved(resolved);
        return toResponse(resolved);
    }

    public CommentDto.Response addComment(UUID incidentId, CommentDto.Request request) {
        Incident incident = findById(incidentId);
        Comment comment = Comment.builder()
                .incident(incident)
                .authorId(request.getAuthorId())
                .authorName(request.getAuthorName())
                .content(request.getContent())
                .type(request.getType() != null ? request.getType() : Comment.CommentType.USER)
                .build();
        incident.getComments().add(comment);
        incidentRepository.save(incident);
        return toCommentResponse(comment);
    }

    public AttachmentDto.Response uploadAttachment(UUID incidentId, MultipartFile file, UUID userId) {
        Incident incident = findById(incidentId);
        String objectKey = storageService.uploadFile(file, incidentId);
        String downloadUrl = storageService.generatePresignedUrl(objectKey);

        Attachment attachment = Attachment.builder()
                .incident(incident)
                .fileName(file.getOriginalFilename())
                .fileType(file.getContentType())
                .fileSize(file.getSize())
                .minioKey(objectKey)
                .downloadUrl(downloadUrl)
                .uploadedBy(userId)
                .build();
        incident.getAttachments().add(attachment);
        incidentRepository.save(incident);
        return toAttachmentResponse(attachment);
    }

    // ── Mappers ────────────────────────────────────────────

    private IncidentDto.Response toResponse(Incident i) {
        return IncidentDto.Response.builder()
                .id(i.getId())
                .title(i.getTitle())
                .description(i.getDescription())
                .status(i.getStatus())
                .priority(i.getPriority())
                .category(i.getCategory())
                .reportedBy(i.getReportedBy())
                .assignedTo(i.getAssignedTo())
                .department(i.getDepartment())
                .riskScore(i.getRiskScore())
                .aiDiagnosis(i.getAiDiagnosis())
                .similarIncidentId(i.getSimilarIncidentId())
                .similarityScore(i.getSimilarityScore())
                .comments(i.getComments().stream().map(this::toCommentResponse).collect(Collectors.toList()))
                .attachments(i.getAttachments().stream().map(this::toAttachmentResponse).collect(Collectors.toList()))
                .resolvedAt(i.getResolvedAt())
                .createdAt(i.getCreatedAt())
                .updatedAt(i.getUpdatedAt())
                .build();
    }

    private IncidentDto.Summary toSummary(Incident i) {
        return IncidentDto.Summary.builder()
                .id(i.getId()).title(i.getTitle()).status(i.getStatus())
                .priority(i.getPriority()).category(i.getCategory())
                .reportedBy(i.getReportedBy()).assignedTo(i.getAssignedTo())
                .riskScore(i.getRiskScore()).createdAt(i.getCreatedAt())
                .build();
    }

    private CommentDto.Response toCommentResponse(Comment c) {
        return CommentDto.Response.builder()
                .id(c.getId()).authorId(c.getAuthorId()).authorName(c.getAuthorName())
                .content(c.getContent()).type(c.getType()).createdAt(c.getCreatedAt())
                .build();
    }

    private AttachmentDto.Response toAttachmentResponse(Attachment a) {
        return AttachmentDto.Response.builder()
                .id(a.getId()).fileName(a.getFileName()).fileType(a.getFileType())
                .fileSize(a.getFileSize()).downloadUrl(a.getDownloadUrl())
                .uploadedBy(a.getUploadedBy()).uploadedAt(a.getUploadedAt())
                .build();
    }

    private Incident findById(UUID id) {
        return incidentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Incident non trouvé: " + id));
    }
}
