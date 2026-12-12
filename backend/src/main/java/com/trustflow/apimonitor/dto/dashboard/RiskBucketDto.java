package com.trustflow.apimonitor.dto.dashboard;

public record RiskBucketDto(
    String label,
    String category,
    long count
) {
}
