package com.incidents.analytics.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "analytics_events")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class AnalyticsEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String eventType;         // INCIDENT_CREATED, INCIDENT_UPDATED, INCIDENT_RESOLVED

    @Column(nullable = false)
    private String incidentId;

    @Column
    private String status;

    @Column
    private String priority;

    @Column
    private String category;

    @Column
    private String department;

    @Column
    private Integer riskScore;

    @Column
    private Long resolutionTimeMinutes;  // null si pas encore résolu

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime recordedAt;
}
