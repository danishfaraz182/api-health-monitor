package com.trustflow.apimonitor.dto.incident;

import com.trustflow.apimonitor.entity.EnvironmentType;
import com.trustflow.apimonitor.entity.IncidentSeverity;
import com.trustflow.apimonitor.entity.IncidentStatus;

import java.time.Instant;
import java.util.List;

public record IncidentResponse(
    Long id,
    String incidentCode,
    Long serviceId,
    String serviceName,
    EnvironmentType serviceEnvironment,
    Integer riskScore,
    IncidentSeverity severity,
    IncidentStatus status,
    String title,
    List<String> triggeredRules,
    Double observedResponseTimeMs,
    Double observedDbConnectionUsagePct,
    Double observedTimeoutRatePct,
    Double observedFailureRatePct,
    String summary,
    List<String> possibleCauses,
    List<String> recommendedActions,
    boolean simulated,
    Instant createdAt,
    Instant acknowledgedAt,
    Instant resolvedAt,
    Instant updatedAt,
    List<IncidentEvidenceDto> evidences
) {
}
