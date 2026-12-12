package com.trustflow.apimonitor.dto.metric;

public record BaselineStatsDto(
    Double avgResponseTimeMs,
    Double avgDbConnectionUsagePct,
    Double avgTimeoutRatePct,
    Double avgFailureRatePct,
    long sampleCount
) {
}
