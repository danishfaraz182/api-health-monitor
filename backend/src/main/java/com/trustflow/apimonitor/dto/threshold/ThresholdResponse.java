package com.trustflow.apimonitor.dto.threshold;

import java.time.Instant;

public record ThresholdResponse(
    Long id,
    String configName,
    Double maxResponseTimeMs,
    Double maxDbConnectionUsagePct,
    Double maxTimeoutRatePct,
    Double maxFailureRatePct,
    Integer weightResponseTime,
    Integer weightDbConnection,
    Integer weightTimeoutRate,
    Integer weightFailureRate,
    Integer incidentRiskThreshold,
    Integer criticalRiskThreshold,
    boolean active,
    Instant createdAt,
    Instant updatedAt
) {
}
