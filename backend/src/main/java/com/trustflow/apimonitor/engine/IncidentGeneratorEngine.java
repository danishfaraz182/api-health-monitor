package com.trustflow.apimonitor.engine;

import com.trustflow.apimonitor.dto.metric.BaselineStatsDto;
import com.trustflow.apimonitor.entity.*;
import com.trustflow.apimonitor.repository.IncidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class IncidentGeneratorEngine {

    private static final DateTimeFormatter CODE_DATE_FMT =
        DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final IncidentRepository incidentRepository;
    private final RootCauseDiagnosticEngine diagnosticEngine;

    public Optional<Incident> evaluateAndGenerateIncident(
        MonitoredService service,
        double responseTimeMs,
        double dbConnectionUsagePct,
        double timeoutRatePct,
        double failureRatePct,
        boolean simulated,
        RiskThreshold threshold,
        BaselineStatsDto baseline,
        RiskEvaluationResult evaluation
    ) {
        boolean shouldTrigger = evaluation.healthStatus() == HealthStatus.DOWN
            || evaluation.riskScore() >= threshold.getIncidentRiskThreshold();

        if (!shouldTrigger || evaluation.triggeredRules().isEmpty()) {
            return Optional.empty();
        }

        String signature = evaluation.triggeredRules().stream()
            .sorted()
            .collect(Collectors.joining("|"));

        Optional<Incident> existingOpen = incidentRepository.findFirstByServiceIdAndStatusInAndConditionSignature(
            service.getId(),
            List.of(IncidentStatus.OPEN, IncidentStatus.INVESTIGATING),
            signature
        );

        IncidentSeverity severity = resolveSeverity(evaluation, threshold);

        if (existingOpen.isPresent()) {
            Incident existing = existingOpen.get();
            if (evaluation.riskScore() > existing.getRiskScore()) {
                existing.setRiskScore(evaluation.riskScore());
                existing.setSeverity(severity);
            }
            existing.setObservedResponseTimeMs(responseTimeMs);
            existing.setObservedDbConnectionUsagePct(dbConnectionUsagePct);
            existing.setObservedTimeoutRatePct(timeoutRatePct);
            existing.setObservedFailureRatePct(failureRatePct);
            return Optional.of(incidentRepository.save(existing));
        }

        RootCauseDiagnosticEngine.DiagnosticReport report = diagnosticEngine.diagnose(
            service.getName(),
            responseTimeMs,
            dbConnectionUsagePct,
            timeoutRatePct,
            failureRatePct,
            threshold,
            baseline,
            evaluation
        );

        String code = "INC-" + CODE_DATE_FMT.format(Instant.now()) + "-"
            + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Incident incident = Incident.builder()
            .incidentCode(code)
            .service(service)
            .riskScore(evaluation.riskScore())
            .severity(severity)
            .status(IncidentStatus.OPEN)
            .title(report.title())
            .conditionSignature(signature)
            .triggeredRules(String.join(",", evaluation.triggeredRules()))
            .observedResponseTimeMs(responseTimeMs)
            .observedDbConnectionUsagePct(dbConnectionUsagePct)
            .observedTimeoutRatePct(timeoutRatePct)
            .observedFailureRatePct(failureRatePct)
            .summary(report.summary())
            .possibleCauses(String.join("\n", report.possibleCauses()))
            .recommendedActions(String.join("\n", report.recommendedActions()))
            .simulated(simulated)
            .build();

        for (IncidentEvidence evidence : report.evidences()) {
            incident.addEvidence(evidence);
        }

        return Optional.of(incidentRepository.save(incident));
    }

    private IncidentSeverity resolveSeverity(RiskEvaluationResult evaluation, RiskThreshold threshold) {
        if (evaluation.healthStatus() == HealthStatus.DOWN || evaluation.riskScore() >= threshold.getCriticalRiskThreshold()) {
            return IncidentSeverity.CRITICAL;
        }
        if (evaluation.riskScore() >= 70) {
            return IncidentSeverity.HIGH;
        }
        if (evaluation.riskScore() >= 50) {
            return IncidentSeverity.MEDIUM;
        }
        return IncidentSeverity.LOW;
    }
}
