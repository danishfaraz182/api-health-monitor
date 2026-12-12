package com.trustflow.apimonitor.dto.risk;

import com.trustflow.apimonitor.entity.EnvironmentType;
import com.trustflow.apimonitor.entity.HealthStatus;

import java.time.Instant;
import java.util.List;

public record RiskAssessmentDto(
    Long serviceId,
    String serviceName,
    EnvironmentType environment,
    Integer riskScore,
    HealthStatus classification,
    Double latestResponseTimeMs,
    Double latestDbConnectionUsagePct,
    Double latestTimeoutRatePct,
    Double latestFailureRatePct,
    List<String> triggeredRules,
    List<String> baselineDeviations,
    Instant evaluatedAt
) {
}
