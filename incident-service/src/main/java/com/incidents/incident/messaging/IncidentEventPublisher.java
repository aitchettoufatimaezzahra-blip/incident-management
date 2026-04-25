package com.incidents.incident.messaging;

import com.incidents.incident.entity.Incident;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class IncidentEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public static final String EXCHANGE = "incidents.exchange";
    public static final String CREATED_KEY = "incident.created";
    public static final String UPDATED_KEY = "incident.updated";
    public static final String RESOLVED_KEY = "incident.resolved";

    public void publishIncidentCreated(Incident incident) {
        publish(CREATED_KEY, buildEvent("INCIDENT_CREATED", incident));
    }

    public void publishIncidentUpdated(Incident incident) {
        publish(UPDATED_KEY, buildEvent("INCIDENT_UPDATED", incident));
    }

    public void publishIncidentResolved(Incident incident) {
        publish(RESOLVED_KEY, buildEvent("INCIDENT_RESOLVED", incident));
    }

    private void publish(String routingKey, Map<String, Object> event) {
        try {
            rabbitTemplate.convertAndSend(EXCHANGE, routingKey, event);
            log.info("Event publié: {} pour incident: {}", routingKey, event.get("incidentId"));
        } catch (Exception e) {
            log.error("Erreur publication event: {}", e.getMessage());
        }
    }

    private Map<String, Object> buildEvent(String type, Incident incident) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", type);
        event.put("incidentId", incident.getId().toString());
        event.put("status", incident.getStatus().name());
        event.put("priority", incident.getPriority().name());
        event.put("category", incident.getCategory().name());
        event.put("department", incident.getDepartment());
        event.put("riskScore", incident.getRiskScore());
        event.put("timestamp", LocalDateTime.now().toString());
        return event;
    }
}
