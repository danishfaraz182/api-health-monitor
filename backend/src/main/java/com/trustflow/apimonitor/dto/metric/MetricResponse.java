package com.trustflow.apimonitor.dto.metric;

import com.trustflow.apimonitor.entity.HealthStatus;

import java.time.Instant;
import java.util.List;

public record MetricResponse(
    Long id,
    Long serviceId,
    String serviceName,
    Double responseTimeMs,
    Double dbConnectionUsagePct,
    Double timeoutRatePct,
    Double failureRatePct,
    Long requestCount,
    Integer calculatedRiskScore,
    HealthStatus healthStatus,
    boolean simulated,
    Instant recordedAt,
    List<String> triggeredRules,
    Long generatedIncidentId
) {
}
