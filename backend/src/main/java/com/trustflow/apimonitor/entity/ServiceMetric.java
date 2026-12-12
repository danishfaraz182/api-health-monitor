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
    name = "service_metrics",
    indexes = {
        @Index(name = "idx_metrics_service_recorded", columnList = "service_id, recorded_at"),
        @Index(name = "idx_metrics_recorded", columnList = "recorded_at")
    }
)
public class ServiceMetric extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false, foreignKey = @ForeignKey(name = "fk_metrics_service"))
    private MonitoredService service;

    @Column(name = "response_time_ms", nullable = false)
    private Double responseTimeMs;

    @Column(name = "db_connection_usage_pct", nullable = false)
    private Double dbConnectionUsagePct;

    @Column(name = "timeout_rate_pct", nullable = false)
    private Double timeoutRatePct;

    @Column(name = "failure_rate_pct", nullable = false)
    private Double failureRatePct;

    @Column(name = "request_count", nullable = false)
    @Builder.Default
    private Long requestCount = 0L;

    @Column(name = "calculated_risk_score", nullable = false)
    @Builder.Default
    private Integer calculatedRiskScore = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "health_status", nullable = false, length = 32)
    private HealthStatus healthStatus;

    @Column(name = "is_simulated", nullable = false)
    @Builder.Default
    private boolean simulated = false;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @PrePersist
    protected void onMetricPersist() {
        super.onCreate();
        if (this.recordedAt == null) {
            this.recordedAt = Instant.now();
        }
    }
}
