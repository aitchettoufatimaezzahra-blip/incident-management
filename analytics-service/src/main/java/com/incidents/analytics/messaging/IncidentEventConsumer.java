package com.incidents.analytics.messaging;

import com.incidents.analytics.entity.AnalyticsEvent;
import com.incidents.analytics.repository.AnalyticsEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class IncidentEventConsumer {

    private final AnalyticsEventRepository eventRepository;

    @RabbitListener(queues = "analytics.incident.created")
    public void onIncidentCreated(Map<String, Object> event) {
        saveEvent("INCIDENT_CREATED", event);
    }

    @RabbitListener(queues = "analytics.incident.updated")
    public void onIncidentUpdated(Map<String, Object> event) {
        saveEvent("INCIDENT_UPDATED", event);
    }

    @RabbitListener(queues = "analytics.incident.resolved")
    public void onIncidentResolved(Map<String, Object> event) {
        saveEvent("INCIDENT_RESOLVED", event);
    }

    private void saveEvent(String type, Map<String, Object> event) {
        try {
            AnalyticsEvent analyticsEvent = AnalyticsEvent.builder()
                    .eventType(type)
                    .incidentId(String.valueOf(event.getOrDefault("incidentId", "")))
                    .status(String.valueOf(event.getOrDefault("status", "")))
                    .priority(String.valueOf(event.getOrDefault("priority", "")))
                    .category(String.valueOf(event.getOrDefault("category", "")))
                    .department(String.valueOf(event.getOrDefault("department", "")))
                    .riskScore(parseIntOrNull(event.get("riskScore")))
                    .build();

            eventRepository.save(analyticsEvent);
            log.info("Event analytics enregistré: {} pour incident: {}", type, event.get("incidentId"));
        } catch (Exception e) {
            log.error("Erreur sauvegarde event analytics: {}", e.getMessage());
        }
    }

    private Integer parseIntOrNull(Object val) {
        if (val == null) return null;
        try { return Integer.parseInt(val.toString()); }
        catch (NumberFormatException e) { return null; }
    }
}
