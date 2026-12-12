package com.trustflow.apimonitor.dto.service;

import com.trustflow.apimonitor.entity.EnvironmentType;
import com.trustflow.apimonitor.entity.HealthStatus;

import java.time.Instant;

public record ServiceResponse(
    Long id,
    String name,
    String serviceUrl,
    EnvironmentType environment,
    String description,
    HealthStatus healthStatus,
    Integer currentRiskScore,
    Double latestResponseTimeMs,
    Double latestDbConnectionUsagePct,
    Double latestTimeoutRatePct,
    Double latestFailureRatePct,
    Instant lastMonitoredAt,
    Instant createdAt,
    Instant updatedAt
) {
}
