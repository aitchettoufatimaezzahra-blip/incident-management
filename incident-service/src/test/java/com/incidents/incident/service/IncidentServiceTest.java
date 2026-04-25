package com.incidents.incident.service;

import com.incidents.incident.dto.IncidentDto;
import com.incidents.incident.entity.Incident;
import com.incidents.incident.messaging.IncidentEventPublisher;
import com.incidents.incident.repository.IncidentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests IncidentService")
class IncidentServiceTest {

    @Mock private IncidentRepository incidentRepository;
    @Mock private MinioStorageService storageService;
    @Mock private IncidentEventPublisher eventPublisher;

    @InjectMocks private IncidentService incidentService;

    private UUID userId;
    private Incident sampleIncident;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        sampleIncident = Incident.builder()
                .id(UUID.randomUUID())
                .title("Serveur en panne")
                .description("Le serveur de production ne répond plus")
                .priority(Incident.Priority.HIGH)
                .category(Incident.Category.NETWORK)
                .status(Incident.IncidentStatus.OPEN)
                .reportedBy(userId)
                .department("IT")
                .build();
    }

    @Test
    @DisplayName("Créer un incident - succès")
    void createIncident_Success() {
        IncidentDto.CreateRequest request = IncidentDto.CreateRequest.builder()
                .title("Serveur en panne")
                .description("Le serveur de production ne répond plus")
                .priority(Incident.Priority.HIGH)
                .category(Incident.Category.NETWORK)
                .department("IT")
                .reportedBy(userId)
                .build();

        when(incidentRepository.save(any(Incident.class))).thenReturn(sampleIncident);

        IncidentDto.Response response = incidentService.createIncident(request);

        assertThat(response).isNotNull();
        assertThat(response.getTitle()).isEqualTo("Serveur en panne");
        assertThat(response.getStatus()).isEqualTo(Incident.IncidentStatus.OPEN);
        assertThat(response.getPriority()).isEqualTo(Incident.Priority.HIGH);

        verify(incidentRepository).save(any(Incident.class));
        verify(eventPublisher).publishIncidentCreated(any(Incident.class));
    }

    @Test
    @DisplayName("Récupérer un incident par ID - succès")
    void getIncidentById_Found() {
        when(incidentRepository.findById(sampleIncident.getId()))
                .thenReturn(Optional.of(sampleIncident));

        IncidentDto.Response response = incidentService.getIncidentById(sampleIncident.getId());

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(sampleIncident.getId());
        assertThat(response.getTitle()).isEqualTo("Serveur en panne");
    }

    @Test
    @DisplayName("Récupérer un incident par ID - non trouvé")
    void getIncidentById_NotFound() {
        UUID unknownId = UUID.randomUUID();
        when(incidentRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> incidentService.getIncidentById(unknownId))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Incident non trouvé");
    }

    @Test
    @DisplayName("Lister tous les incidents")
    void getAllIncidents_ReturnsList() {
        when(incidentRepository.findAll()).thenReturn(List.of(sampleIncident));

        List<IncidentDto.Summary> results = incidentService.getAllIncidents();

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTitle()).isEqualTo("Serveur en panne");
    }

    @Test
    @DisplayName("Assigner un incident à un technicien")
    void assignIncident_ChangesStatusAndAssignee() {
        UUID techId = UUID.randomUUID();
        Incident assigned = Incident.builder()
                .id(sampleIncident.getId())
                .title(sampleIncident.getTitle())
                .description(sampleIncident.getDescription())
                .priority(sampleIncident.getPriority())
                .category(sampleIncident.getCategory())
                .status(Incident.IncidentStatus.IN_PROGRESS)
                .reportedBy(userId)
                .assignedTo(techId)
                .department("IT")
                .build();

        when(incidentRepository.findById(sampleIncident.getId()))
                .thenReturn(Optional.of(sampleIncident));
        when(incidentRepository.save(any())).thenReturn(assigned);

        IncidentDto.Response response = incidentService.assignIncident(sampleIncident.getId(), techId);

        assertThat(response.getStatus()).isEqualTo(Incident.IncidentStatus.IN_PROGRESS);
        assertThat(response.getAssignedTo()).isEqualTo(techId);
    }

    @Test
    @DisplayName("Résoudre un incident")
    void resolveIncident_ChangesStatusToResolved() {
        sampleIncident.setAssignedTo(UUID.randomUUID());
        Incident resolved = Incident.builder()
                .id(sampleIncident.getId())
                .title(sampleIncident.getTitle())
                .description(sampleIncident.getDescription())
                .priority(sampleIncident.getPriority())
                .category(sampleIncident.getCategory())
                .status(Incident.IncidentStatus.RESOLVED)
                .reportedBy(userId)
                .assignedTo(sampleIncident.getAssignedTo())
                .department("IT")
                .build();

        when(incidentRepository.findById(sampleIncident.getId()))
                .thenReturn(Optional.of(sampleIncident));
        when(incidentRepository.save(any())).thenReturn(resolved);

        IncidentDto.Response response = incidentService.resolveIncident(
                sampleIncident.getId(), "Serveur redémarré avec succès");

        assertThat(response.getStatus()).isEqualTo(Incident.IncidentStatus.RESOLVED);
        verify(eventPublisher).publishIncidentResolved(any(Incident.class));
    }
}
