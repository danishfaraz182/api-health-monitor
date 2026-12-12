package com.trustflow.apimonitor.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
    name = "risk_thresholds",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_thresholds_name", columnNames = "config_name")
    },
    indexes = {
        @Index(name = "idx_thresholds_active", columnList = "is_active")
    }
)
public class RiskThreshold extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "config_name", nullable = false, length = 100)
    private String configName;

    @Column(name = "max_response_time_ms", nullable = false)
    @Builder.Default
    private Double maxResponseTimeMs = 500.0;

    @Column(name = "max_db_connection_usage_pct", nullable = false)
    @Builder.Default
    private Double maxDbConnectionUsagePct = 80.0;

    @Column(name = "max_timeout_rate_pct", nullable = false)
    @Builder.Default
    private Double maxTimeoutRatePct = 5.0;

    @Column(name = "max_failure_rate_pct", nullable = false)
    @Builder.Default
    private Double maxFailureRatePct = 5.0;

    @Column(name = "weight_response_time", nullable = false)
    @Builder.Default
    private Integer weightResponseTime = 25;

    @Column(name = "weight_db_connection", nullable = false)
    @Builder.Default
    private Integer weightDbConnection = 25;

    @Column(name = "weight_timeout_rate", nullable = false)
    @Builder.Default
    private Integer weightTimeoutRate = 30;

    @Column(name = "weight_failure_rate", nullable = false)
    @Builder.Default
    private Integer weightFailureRate = 20;

    @Column(name = "incident_risk_threshold", nullable = false)
    @Builder.Default
    private Integer incidentRiskThreshold = 50;

    @Column(name = "critical_risk_threshold", nullable = false)
    @Builder.Default
    private Integer criticalRiskThreshold = 90;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
