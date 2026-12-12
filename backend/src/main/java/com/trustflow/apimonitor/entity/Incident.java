package com.trustflow.apimonitor.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
    name = "incidents",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_incidents_code", columnNames = "incident_code")
    },
    indexes = {
        @Index(name = "idx_incidents_service_status", columnList = "service_id, status"),
        @Index(name = "idx_incidents_severity", columnList = "severity"),
        @Index(name = "idx_incidents_status", columnList = "status"),
        @Index(name = "idx_incidents_created", columnList = "created_at")
    }
)
public class Incident extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "incident_code", nullable = false, length = 40)
    private String incidentCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false, foreignKey = @ForeignKey(name = "fk_incidents_service"))
    private MonitoredService service;

    @Column(name = "risk_score", nullable = false)
    private Integer riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 32)
    private IncidentSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    @Builder.Default
    private IncidentStatus status = IncidentStatus.OPEN;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "condition_signature", nullable = false, length = 255)
    private String conditionSignature;

    @Column(name = "triggered_rules", nullable = false, length = 500)
    private String triggeredRules;

    @Column(name = "observed_response_time_ms", nullable = false)
    private Double observedResponseTimeMs;

    @Column(name = "observed_db_connection_usage_pct", nullable = false)
    private Double observedDbConnectionUsagePct;

    @Column(name = "observed_timeout_rate_pct", nullable = false)
    private Double observedTimeoutRatePct;

    @Column(name = "observed_failure_rate_pct", nullable = false)
    private Double observedFailureRatePct;

    @Column(name = "summary", nullable = false, columnDefinition = "TEXT")
    private String summary;

    @Column(name = "possible_causes", nullable = false, columnDefinition = "TEXT")
    private String possibleCauses;

    @Column(name = "recommended_actions", nullable = false, columnDefinition = "TEXT")
    private String recommendedActions;

    @Column(name = "is_simulated", nullable = false)
    @Builder.Default
    private boolean simulated = false;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @OneToMany(mappedBy = "incident", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<IncidentEvidence> evidences = new ArrayList<>();

    public void addEvidence(IncidentEvidence evidence) {
        evidences.add(evidence);
        evidence.setIncident(this);
    }
}
