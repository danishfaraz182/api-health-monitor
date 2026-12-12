package com.trustflow.apimonitor.dto.dashboard;

public record TrendPointDto(
    String timestampLabel,
    Double avgResponseTimeMs,
    Double avgDbConnectionUsagePct,
    Double avgFailureRatePct,
    Double avgTimeoutRatePct,
    long sampleCount
) {
}
