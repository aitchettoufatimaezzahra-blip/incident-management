package com.incidents.analytics.repository;

import com.incidents.analytics.entity.AnalyticsEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface AnalyticsEventRepository extends JpaRepository<AnalyticsEvent, UUID> {

    List<AnalyticsEvent> findByEventType(String eventType);

    List<AnalyticsEvent> findByRecordedAtBetween(LocalDateTime start, LocalDateTime end);

    @Query("SELECT a.category, COUNT(a) FROM AnalyticsEvent a WHERE a.eventType = 'INCIDENT_CREATED' GROUP BY a.category")
    List<Object[]> countByCategory();

    @Query("SELECT a.priority, COUNT(a) FROM AnalyticsEvent a WHERE a.eventType = 'INCIDENT_CREATED' GROUP BY a.priority")
    List<Object[]> countByPriority();

    @Query("SELECT a.department, COUNT(a) FROM AnalyticsEvent a WHERE a.eventType = 'INCIDENT_CREATED' GROUP BY a.department ORDER BY COUNT(a) DESC")
    List<Object[]> countByDepartment();

    @Query("SELECT DATE(a.recordedAt), COUNT(a) FROM AnalyticsEvent a " +
           "WHERE a.eventType = 'INCIDENT_CREATED' AND a.recordedAt >= :since " +
           "GROUP BY DATE(a.recordedAt) ORDER BY DATE(a.recordedAt)")
    List<Object[]> countCreatedPerDay(@Param("since") LocalDateTime since);

    @Query("SELECT DATE(a.recordedAt), COUNT(a) FROM AnalyticsEvent a " +
           "WHERE a.eventType = 'INCIDENT_RESOLVED' AND a.recordedAt >= :since " +
           "GROUP BY DATE(a.recordedAt) ORDER BY DATE(a.recordedAt)")
    List<Object[]> countResolvedPerDay(@Param("since") LocalDateTime since);

    @Query("SELECT AVG(a.resolutionTimeMinutes) FROM AnalyticsEvent a " +
           "WHERE a.eventType = 'INCIDENT_RESOLVED' AND a.resolutionTimeMinutes IS NOT NULL")
    Double avgResolutionTime();

    @Query("SELECT AVG(a.resolutionTimeMinutes) FROM AnalyticsEvent a " +
           "WHERE a.eventType = 'INCIDENT_RESOLVED' AND a.priority = :priority AND a.resolutionTimeMinutes IS NOT NULL")
    Double avgResolutionTimeByPriority(@Param("priority") String priority);

    @Query("SELECT COUNT(a) FROM AnalyticsEvent a WHERE a.eventType = :type AND a.recordedAt >= :since")
    long countByEventTypeSince(@Param("type") String type, @Param("since") LocalDateTime since);
}
