package com.trustflow.apimonitor.repository;

import com.trustflow.apimonitor.entity.IncidentEvidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentEvidenceRepository extends JpaRepository<IncidentEvidence, Long> {
    List<IncidentEvidence> findByIncidentIdOrderByIdAsc(Long incidentId);
}
