package com.trustflow.apimonitor.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
    name = "services",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_services_name_env", columnNames = {"name", "environment"})
    },
    indexes = {
        @Index(name = "idx_services_env", columnList = "environment"),
        @Index(name = "idx_services_status", columnList = "health_status"),
        @Index(name = "idx_services_risk", columnList = "current_risk_score")
    }
)
public class MonitoredService extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "service_url", nullable = false, length = 500)
    private String serviceUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "environment", nullable = false, length = 32)
    private EnvironmentType environment;

    @Column(name = "description", length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "health_status", nullable = false, length = 32)
    @Builder.Default
    private HealthStatus healthStatus = HealthStatus.HEALTHY;

    @Column(name = "current_risk_score", nullable = false)
    @Builder.Default
    private Integer currentRiskScore = 0;

    @Column(name = "latest_response_time_ms", nullable = false)
    @Builder.Default
    private Double latestResponseTimeMs = 0.0;

    @Column(name = "latest_db_connection_usage_pct", nullable = false)
    @Builder.Default
    private Double latestDbConnectionUsagePct = 0.0;

    @Column(name = "latest_timeout_rate_pct", nullable = false)
    @Builder.Default
    private Double latestTimeoutRatePct = 0.0;

    @Column(name = "latest_failure_rate_pct", nullable = false)
    @Builder.Default
    private Double latestFailureRatePct = 0.0;

    @Column(name = "last_monitored_at")
    private Instant lastMonitoredAt;
}
