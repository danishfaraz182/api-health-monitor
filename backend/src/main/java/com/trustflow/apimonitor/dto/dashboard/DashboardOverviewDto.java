package com.trustflow.apimonitor.dto.dashboard;

import com.trustflow.apimonitor.entity.HealthStatus;

import java.time.Instant;
import java.util.List;

public record DashboardOverviewDto(
    long totalServices,
    long healthyServices,
    long warningServices,
    long criticalServices,
    long downServices,
    long openIncidents,
    HealthStatus overallSystemHealth,
    Double averageRiskScore,
    Instant lastUpdatedAt,
    Instant latestMonitoringActivityAt,
    boolean containsSimulatedData,
    List<TrendPointDto> metricsTrend,
    List<RiskBucketDto> riskDistribution
) {
}
