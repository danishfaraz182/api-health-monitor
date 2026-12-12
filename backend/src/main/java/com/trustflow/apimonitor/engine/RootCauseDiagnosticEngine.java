package com.trustflow.apimonitor.engine;

import com.trustflow.apimonitor.dto.metric.BaselineStatsDto;
import com.trustflow.apimonitor.entity.EvidenceType;
import com.trustflow.apimonitor.entity.IncidentEvidence;
import com.trustflow.apimonitor.entity.RiskThreshold;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class RootCauseDiagnosticEngine {

    public record DiagnosticReport(
        String title,
        String summary,
        List<String> possibleCauses,
        List<String> recommendedActions,
        List<IncidentEvidence> evidences
    ) {
    }

    public DiagnosticReport diagnose(
        String serviceName,
        double responseTimeMs,
        double dbConnectionUsagePct,
        double timeoutRatePct,
        double failureRatePct,
        RiskThreshold threshold,
        BaselineStatsDto baseline,
        RiskEvaluationResult evaluation
    ) {
        List<IncidentEvidence> evidences = new ArrayList<>();
        Set<String> possibleCauses = new LinkedHashSet<>();
        Set<String> recommendedActions = new LinkedHashSet<>();

        List<String> rules = evaluation.triggeredRules();
        boolean highLatency = rules.contains(RiskScoringEngine.RULE_HIGH_RESPONSE_TIME);
        boolean highDb = rules.contains(RiskScoringEngine.RULE_HIGH_DB_CONNECTION);
        boolean highTimeout = rules.contains(RiskScoringEngine.RULE_HIGH_TIMEOUT_RATE);
        boolean highFailure = rules.contains(RiskScoringEngine.RULE_HIGH_FAILURE_RATE);
        boolean serviceDown = rules.contains(RiskScoringEngine.RULE_SERVICE_UNREACHABLE);

        if (highLatency) {
            evidences.add(IncidentEvidence.builder()
                .evidenceType(EvidenceType.METRIC_BREACH)
                .metricName("Response Time")
                .observedValue(String.format("%.1f ms", responseTimeMs))
                .thresholdOrBaseline(String.format("Max %.1f ms", threshold.getMaxResponseTimeMs()))
                .description(String.format("Observed response time (%.1f ms) exceeded configured threshold (%.1f ms).",
                    responseTimeMs, threshold.getMaxResponseTimeMs()))
                .build());
            possibleCauses.add("Slow downstream dependency calls or unindexed database queries increasing request latency.");
            possibleCauses.add("Thread pool saturation or CPU contention under elevated request concurrency.");
            recommendedActions.add("Profile slow endpoints and inspect database query execution plans for missing indexes.");
            recommendedActions.add("Review HTTP/worker thread pool utilization and apply caching for hot read paths.");
        }

        if (highDb) {
            evidences.add(IncidentEvidence.builder()
                .evidenceType(EvidenceType.METRIC_BREACH)
                .metricName("Database Connection Usage")
                .observedValue(String.format("%.1f%%", dbConnectionUsagePct))
                .thresholdOrBaseline(String.format("Max %.1f%%", threshold.getMaxDbConnectionUsagePct()))
                .description(String.format("Observed DB connection pool usage (%.1f%%) exceeded configured threshold (%.1f%%).",
                    dbConnectionUsagePct, threshold.getMaxDbConnectionUsagePct()))
                .build());
            possibleCauses.add("Database connection pool exhaustion caused by long-running transactions or leaked connections.");
            possibleCauses.add("Sudden traffic spike exceeding HikariCP maximum-pool-size capacity.");
            recommendedActions.add("Audit active database sessions for lock contention or uncommitted long transactions.");
            recommendedActions.add("Verify connection pool leak detection settings and tune pool size vs DB max_connections.");
        }

        if (highTimeout) {
            evidences.add(IncidentEvidence.builder()
                .evidenceType(EvidenceType.METRIC_BREACH)
                .metricName("Request Timeout Rate")
                .observedValue(String.format("%.2f%%", timeoutRatePct))
                .thresholdOrBaseline(String.format("Max %.2f%%", threshold.getMaxTimeoutRatePct()))
                .description(String.format("Observed request timeout rate (%.2f%%) exceeded configured threshold (%.2f%%).",
                    timeoutRatePct, threshold.getMaxTimeoutRatePct()))
                .build());
            possibleCauses.add("Downstream service or network latency causing upstream client read timeouts.");
            possibleCauses.add("Blocked worker threads waiting on saturated database or external API sockets.");
            recommendedActions.add("Enable circuit breakers and enforce bounded connect/read timeouts on outbound clients.");
            recommendedActions.add("Check upstream/downstream network health and DNS/load-balancer saturation.");
        }

        if (highFailure) {
            evidences.add(IncidentEvidence.builder()
                .evidenceType(EvidenceType.METRIC_BREACH)
                .metricName("Request Failure Rate")
                .observedValue(String.format("%.2f%%", failureRatePct))
                .thresholdOrBaseline(String.format("Max %.2f%%", threshold.getMaxFailureRatePct()))
                .description(String.format("Observed HTTP 5xx/request failure rate (%.2f%%) exceeded configured threshold (%.2f%%).",
                    failureRatePct, threshold.getMaxFailureRatePct()))
                .build());
            possibleCauses.add("Unhandled application exceptions, failed dependency calls, or recent deployment regressions.");
            possibleCauses.add("Resource exhaustion (memory/connections) triggering HTTP 500/503 responses.");
            recommendedActions.add("Inspect recent application error logs and correlate failure spikes with recent deployments.");
            recommendedActions.add("Verify dependency availability and prepare rollback if error rate persists after config check.");
        }

        if (serviceDown) {
            evidences.add(IncidentEvidence.builder()
                .evidenceType(EvidenceType.METRIC_BREACH)
                .metricName("Service Availability")
                .observedValue(String.format("Failure %.1f%% / Timeout %.1f%%", failureRatePct, timeoutRatePct))
                .thresholdOrBaseline("< 95.0% unavailability")
                .description("Service is effectively unreachable or failing nearly all incoming requests.")
                .build());
            possibleCauses.add("Service process crash, OOM kill, container restart loop, or complete network partition.");
            recommendedActions.add("Check service instance health, container/process logs, and load balancer target status immediately.");
        }

        if (highDb && highLatency) {
            evidences.add(IncidentEvidence.builder()
                .evidenceType(EvidenceType.CORRELATION)
                .metricName("Latency + DB Pool Correlation")
                .observedValue(String.format("%.1f ms / %.1f%% DB", responseTimeMs, dbConnectionUsagePct))
                .thresholdOrBaseline(String.format("%.1f ms / %.1f%% DB", threshold.getMaxResponseTimeMs(), threshold.getMaxDbConnectionUsagePct()))
                .description("Simultaneous spike in response latency and database connection utilization strongly indicates database bottlenecking.")
                .build());
        }

        if (baseline != null && !evaluation.baselineDeviations().isEmpty()) {
            for (String deviation : evaluation.baselineDeviations()) {
                evidences.add(IncidentEvidence.builder()
                    .evidenceType(EvidenceType.BASELINE_DEVIATION)
                    .metricName("Historical Baseline Deviation")
                    .observedValue("Elevated vs baseline")
                    .thresholdOrBaseline(String.format("Avg %.1f ms / %.1f%% DB (%d samples)",
                        baseline.avgResponseTimeMs(), baseline.avgDbConnectionUsagePct(), baseline.sampleCount()))
                    .description(deviation)
                    .build());
            }
        }

        String title = buildTitle(serviceName, evaluation);
        String summary = String.format(
            "%s reached %s state (risk score %d/100) with %d triggered rule(s): %s.",
            serviceName,
            evaluation.healthStatus().name(),
            evaluation.riskScore(),
            rules.size(),
            String.join(", ", rules)
        );

        if (possibleCauses.isEmpty()) {
            possibleCauses.add("Elevated composite risk score across monitored telemetry dimensions.");
        }
        if (recommendedActions.isEmpty()) {
            recommendedActions.add("Monitor service metrics closely and review recent traffic patterns.");
        }

        return new DiagnosticReport(
            title,
            summary,
            new ArrayList<>(possibleCauses),
            new ArrayList<>(recommendedActions),
            evidences
        );
    }

    private String buildTitle(String serviceName, RiskEvaluationResult evaluation) {
        if (evaluation.triggeredRules().contains(RiskScoringEngine.RULE_SERVICE_UNREACHABLE)) {
            return serviceName + " is DOWN / unreachable";
        }
        if (evaluation.triggeredRules().contains(RiskScoringEngine.RULE_HIGH_DB_CONNECTION)
            && evaluation.triggeredRules().contains(RiskScoringEngine.RULE_HIGH_RESPONSE_TIME)) {
            return serviceName + " experiencing DB contention and high latency";
        }
        if (evaluation.triggeredRules().contains(RiskScoringEngine.RULE_HIGH_TIMEOUT_RATE)) {
            return serviceName + " experiencing elevated timeout rate";
        }
        if (evaluation.triggeredRules().contains(RiskScoringEngine.RULE_HIGH_FAILURE_RATE)) {
            return serviceName + " experiencing elevated failure rate";
        }
        return serviceName + " risk threshold exceeded (" + evaluation.healthStatus().name() + ")";
    }
}
