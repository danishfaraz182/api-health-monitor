package com.trustflow.apimonitor.engine;

import com.trustflow.apimonitor.dto.metric.BaselineStatsDto;
import com.trustflow.apimonitor.entity.*;
import com.trustflow.apimonitor.repository.IncidentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncidentGeneratorEngineTest {

    @Mock
    private IncidentRepository incidentRepository;

    private final RootCauseDiagnosticEngine diagnosticEngine = new RootCauseDiagnosticEngine();

    @Test
    void evaluateAndGenerateIncident_createsIncidentWithEvidenceWhenThresholdExceeded() {
        IncidentGeneratorEngine generator = new IncidentGeneratorEngine(incidentRepository, diagnosticEngine);

        MonitoredService service = MonitoredService.builder()
            .id(1L)
            .name("Payment API")
            .serviceUrl("https://api.example.com/pay")
            .environment(EnvironmentType.PRODUCTION)
            .build();

        RiskThreshold threshold = RiskThreshold.builder()
            .configName("Default")
            .maxResponseTimeMs(500.0)
            .maxDbConnectionUsagePct(80.0)
            .maxTimeoutRatePct(5.0)
            .maxFailureRatePct(5.0)
            .incidentRiskThreshold(50)
            .criticalRiskThreshold(90)
            .build();

        RiskEvaluationResult evaluation = new RiskEvaluationResult(
            80,
            HealthStatus.HIGH_RISK,
            List.of(RiskScoringEngine.RULE_HIGH_RESPONSE_TIME, RiskScoringEngine.RULE_HIGH_DB_CONNECTION, RiskScoringEngine.RULE_HIGH_TIMEOUT_RATE),
            List.of("Response time 850.0 ms is 240.0% above historical baseline 250.0 ms")
        );

        when(incidentRepository.findFirstByServiceIdAndStatusInAndConditionSignature(eq(1L), any(), any()))
            .thenReturn(Optional.empty());
        when(incidentRepository.save(any(Incident.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Incident> created = generator.evaluateAndGenerateIncident(
            service, 850.0, 91.0, 7.5, 2.0, true, threshold,
            new BaselineStatsDto(250.0, 45.0, 0.5, 0.2, 10L),
            evaluation
        );

        assertThat(created).isPresent();
        Incident inc = created.get();
        assertThat(inc.getSeverity()).isEqualTo(IncidentSeverity.HIGH);
        assertThat(inc.getStatus()).isEqualTo(IncidentStatus.OPEN);
        assertThat(inc.isSimulated()).isTrue();
        assertThat(inc.getEvidences()).isNotEmpty();
        assertThat(inc.getPossibleCauses()).isNotBlank();
        assertThat(inc.getRecommendedActions()).isNotBlank();
    }

    @Test
    void evaluateAndGenerateIncident_avoidsDuplicateOpenIncidentForSameSignature() {
        IncidentGeneratorEngine generator = new IncidentGeneratorEngine(incidentRepository, diagnosticEngine);

        MonitoredService service = MonitoredService.builder()
            .id(1L)
            .name("Payment API")
            .serviceUrl("https://api.example.com/pay")
            .environment(EnvironmentType.PRODUCTION)
            .build();

        RiskThreshold threshold = RiskThreshold.builder()
            .incidentRiskThreshold(50)
            .criticalRiskThreshold(90)
            .build();

        Incident existing = Incident.builder()
            .id(42L)
            .incidentCode("INC-20261212-AAAAAA")
            .service(service)
            .riskScore(55)
            .severity(IncidentSeverity.MEDIUM)
            .status(IncidentStatus.OPEN)
            .conditionSignature("HIGH_DB_CONNECTION_USAGE|HIGH_RESPONSE_TIME")
            .build();

        RiskEvaluationResult evaluation = new RiskEvaluationResult(
            75,
            HealthStatus.HIGH_RISK,
            List.of(RiskScoringEngine.RULE_HIGH_RESPONSE_TIME, RiskScoringEngine.RULE_HIGH_DB_CONNECTION),
            List.of()
        );

        when(incidentRepository.findFirstByServiceIdAndStatusInAndConditionSignature(
            eq(1L), any(), eq("HIGH_DB_CONNECTION_USAGE|HIGH_RESPONSE_TIME")
        )).thenReturn(Optional.of(existing));
        when(incidentRepository.save(any(Incident.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Incident> updated = generator.evaluateAndGenerateIncident(
            service, 780.0, 92.0, 1.0, 1.0, false, threshold, null, evaluation
        );

        assertThat(updated).isPresent();
        ArgumentCaptor<Incident> captor = ArgumentCaptor.forClass(Incident.class);
        verify(incidentRepository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(42L);
        assertThat(captor.getValue().getRiskScore()).isEqualTo(75);
        assertThat(captor.getValue().getSeverity()).isEqualTo(IncidentSeverity.HIGH);
    }
}
