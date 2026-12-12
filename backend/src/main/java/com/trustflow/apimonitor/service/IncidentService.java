package com.trustflow.apimonitor.service;

import com.trustflow.apimonitor.dto.incident.IncidentEvidenceDto;
import com.trustflow.apimonitor.dto.incident.IncidentResponse;
import com.trustflow.apimonitor.dto.incident.IncidentStatusUpdateRequest;
import com.trustflow.apimonitor.entity.Incident;
import com.trustflow.apimonitor.entity.IncidentSeverity;
import com.trustflow.apimonitor.entity.IncidentStatus;
import com.trustflow.apimonitor.exception.BadRequestException;
import com.trustflow.apimonitor.exception.ResourceNotFoundException;
import com.trustflow.apimonitor.repository.IncidentEvidenceRepository;
import com.trustflow.apimonitor.repository.IncidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class IncidentService {

    private final IncidentRepository incidentRepository;
    private final IncidentEvidenceRepository evidenceRepository;
    private final MonitoredServiceManager serviceManager;

    @Transactional(readOnly = true)
    public List<IncidentResponse> getIncidents(IncidentSeverity severity, IncidentStatus status, Long serviceId) {
        return incidentRepository.filterIncidents(severity, status, serviceId)
            .stream()
            .map(i -> toResponse(i, false))
            .toList();
    }

    @Transactional(readOnly = true)
    public IncidentResponse getIncidentById(Long id) {
        Incident incident = incidentRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + id));
        return toResponse(incident, true);
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> getIncidentsByService(Long serviceId) {
        serviceManager.getEntityById(serviceId);
        return incidentRepository.findByServiceIdOrderByCreatedAtDesc(serviceId)
            .stream()
            .map(i -> toResponse(i, false))
            .toList();
    }

    @Transactional
    public IncidentResponse updateIncidentStatus(Long id, IncidentStatusUpdateRequest request) {
        Incident incident = incidentRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + id));

        IncidentStatus current = incident.getStatus();
        IncidentStatus target = request.status();

        if (current == target) {
            return toResponse(incident, true);
        }

        if (current == IncidentStatus.RESOLVED && target == IncidentStatus.OPEN) {
            throw new BadRequestException("Resolved incidents cannot move directly back to OPEN; mark as INVESTIGATING to reopen");
        }

        incident.setStatus(target);
        Instant now = Instant.now();
        if (target == IncidentStatus.INVESTIGATING) {
            if (incident.getAcknowledgedAt() == null) {
                incident.setAcknowledgedAt(now);
            }
            incident.setResolvedAt(null);
        } else if (target == IncidentStatus.RESOLVED) {
            if (incident.getAcknowledgedAt() == null) {
                incident.setAcknowledgedAt(now);
            }
            incident.setResolvedAt(now);
        }

        Incident saved = incidentRepository.save(incident);
        return toResponse(saved, true);
    }

    public IncidentResponse toResponse(Incident incident, boolean includeEvidence) {
        List<IncidentEvidenceDto> evidences = Collections.emptyList();
        if (includeEvidence) {
            evidences = evidenceRepository.findByIncidentIdOrderByIdAsc(incident.getId())
                .stream()
                .map(e -> new IncidentEvidenceDto(
                    e.getId(),
                    e.getEvidenceType(),
                    e.getMetricName(),
                    e.getObservedValue(),
                    e.getThresholdOrBaseline(),
                    e.getDescription(),
                    e.getCreatedAt()
                ))
                .toList();
        }

        return new IncidentResponse(
            incident.getId(),
            incident.getIncidentCode(),
            incident.getService().getId(),
            incident.getService().getName(),
            incident.getService().getEnvironment(),
            incident.getRiskScore(),
            incident.getSeverity(),
            incident.getStatus(),
            incident.getTitle(),
            splitCsv(incident.getTriggeredRules()),
            incident.getObservedResponseTimeMs(),
            incident.getObservedDbConnectionUsagePct(),
            incident.getObservedTimeoutRatePct(),
            incident.getObservedFailureRatePct(),
            incident.getSummary(),
            splitLines(incident.getPossibleCauses()),
            splitLines(incident.getRecommendedActions()),
            incident.isSimulated(),
            incident.getCreatedAt(),
            incident.getAcknowledgedAt(),
            incident.getResolvedAt(),
            incident.getUpdatedAt(),
            evidences
        );
    }

    private List<String> splitCsv(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(raw.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList();
    }

    private List<String> splitLines(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(raw.split("\\r?\\n"))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList();
    }
}
