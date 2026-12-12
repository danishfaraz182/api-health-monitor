package com.trustflow.apimonitor.engine;

import com.trustflow.apimonitor.entity.HealthStatus;

import java.util.List;

public record RiskEvaluationResult(
    int riskScore,
    HealthStatus healthStatus,
    List<String> triggeredRules,
    List<String> baselineDeviations
) {
}
