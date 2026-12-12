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
    name = "incident_evidence",
    indexes = {
        @Index(name = "idx_evidence_incident", columnList = "incident_id")
    }
)
public class IncidentEvidence extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id", nullable = false, foreignKey = @ForeignKey(name = "fk_evidence_incident"))
    private Incident incident;

    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_type", nullable = false, length = 40)
    private EvidenceType evidenceType;

    @Column(name = "metric_name", nullable = false, length = 80)
    private String metricName;

    @Column(name = "observed_value", nullable = false, length = 120)
    private String observedValue;

    @Column(name = "threshold_or_baseline", nullable = false, length = 120)
    private String thresholdOrBaseline;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;
}
