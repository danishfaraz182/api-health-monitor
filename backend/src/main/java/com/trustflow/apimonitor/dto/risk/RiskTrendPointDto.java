package com.trustflow.apimonitor.dto.risk;

public record RiskTrendPointDto(
    String timestampLabel,
    Double avgRiskScore,
    Integer maxRiskScore,
    long sampleCount
) {
}
