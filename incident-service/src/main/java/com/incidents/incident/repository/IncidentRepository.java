package com.incidents.incident.repository;

import com.incidents.incident.entity.Incident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface IncidentRepository extends JpaRepository<Incident, UUID> {

    List<Incident> findByReportedBy(UUID userId);
    List<Incident> findByAssignedTo(UUID techId);
    List<Incident> findByStatus(Incident.IncidentStatus status);
    List<Incident> findByPriority(Incident.Priority priority);
    List<Incident> findByCategory(Incident.Category category);
    List<Incident> findByDepartment(String department);

    @Query("SELECT i FROM Incident i WHERE i.status IN ('OPEN','IN_PROGRESS') ORDER BY i.priority DESC, i.createdAt ASC")
    List<Incident> findOpenIncidentsByPriority();

    @Query("SELECT i FROM Incident i WHERE i.createdAt BETWEEN :start AND :end")
    List<Incident> findByDateRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(i) FROM Incident i WHERE i.status = :status")
    long countByStatus(@Param("status") Incident.IncidentStatus status);

    @Query("SELECT COUNT(i) FROM Incident i WHERE i.priority = :priority AND i.status NOT IN ('RESOLVED','CLOSED')")
    long countOpenByPriority(@Param("priority") Incident.Priority priority);

    @Query("SELECT i FROM Incident i WHERE i.category = :category AND i.status NOT IN ('RESOLVED','CLOSED') ORDER BY i.createdAt DESC")
    List<Incident> findOpenByCategory(@Param("category") Incident.Category category);

    @Query("SELECT i FROM Incident i WHERE i.riskScore >= :minScore ORDER BY i.riskScore DESC")
    List<Incident> findHighRiskIncidents(@Param("minScore") int minScore);

    // Pour la similarité d'incidents
    @Query("SELECT i FROM Incident i WHERE i.category = :category AND i.id != :excludeId ORDER BY i.createdAt DESC")
    List<Incident> findSimilarByCategoryExcluding(@Param("category") Incident.Category category, @Param("excludeId") UUID excludeId);
}
