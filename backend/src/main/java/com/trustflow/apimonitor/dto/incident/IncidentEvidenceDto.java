package com.trustflow.apimonitor.dto.incident;

import com.trustflow.apimonitor.entity.EvidenceType;

import java.time.Instant;

public record IncidentEvidenceDto(
    Long id,
    EvidenceType evidenceType,
    String metricName,
    String observedValue,
    String thresholdOrBaseline,
    String description,
    Instant createdAt
) {
}
