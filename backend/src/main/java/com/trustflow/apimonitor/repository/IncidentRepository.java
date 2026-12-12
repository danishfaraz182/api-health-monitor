package com.trustflow.apimonitor.repository;

import com.trustflow.apimonitor.entity.Incident;
import com.trustflow.apimonitor.entity.IncidentSeverity;
import com.trustflow.apimonitor.entity.IncidentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {

    Optional<Incident> findFirstByServiceIdAndStatusInAndConditionSignature(
        Long serviceId,
        Collection<IncidentStatus> statuses,
        String conditionSignature
    );

    @EntityGraph(attributePaths = {"service", "evidences"})
    Optional<Incident> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"service"})
    List<Incident> findByServiceIdOrderByCreatedAtDesc(Long serviceId);

    @EntityGraph(attributePaths = {"service"})
    List<Incident> findTop10ByOrderByCreatedAtDesc();

    long countByStatusIn(Collection<IncidentStatus> statuses);

    @EntityGraph(attributePaths = {"service"})
    @Query("""
        SELECT i FROM Incident i
        WHERE (:severity IS NULL OR i.severity = :severity)
          AND (:status IS NULL OR i.status = :status)
          AND (:serviceId IS NULL OR i.service.id = :serviceId)
        ORDER BY i.createdAt DESC
        """)
    List<Incident> filterIncidents(
        @Param("severity") IncidentSeverity severity,
        @Param("status") IncidentStatus status,
        @Param("serviceId") Long serviceId
    );
}
