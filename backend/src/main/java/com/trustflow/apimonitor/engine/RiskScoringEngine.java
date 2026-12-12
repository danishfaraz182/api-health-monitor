package com.trustflow.apimonitor.engine;

import com.trustflow.apimonitor.dto.metric.BaselineStatsDto;
import com.trustflow.apimonitor.entity.HealthStatus;
import com.trustflow.apimonitor.entity.RiskThreshold;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class RiskScoringEngine {

    public static final String RULE_HIGH_RESPONSE_TIME = "HIGH_RESPONSE_TIME";
    public static final String RULE_HIGH_DB_CONNECTION = "HIGH_DB_CONNECTION_USAGE";
    public static final String RULE_HIGH_TIMEOUT_RATE = "HIGH_TIMEOUT_RATE";
    public static final String RULE_HIGH_FAILURE_RATE = "HIGH_FAILURE_RATE";
    public static final String RULE_SERVICE_UNREACHABLE = "SERVICE_UNREACHABLE";

    public RiskEvaluationResult evaluate(
        double responseTimeMs,
        double dbConnectionUsagePct,
        double timeoutRatePct,
        double failureRatePct,
        RiskThreshold threshold,
        BaselineStatsDto baseline
    ) {
        int score = 0;
        List<String> triggeredRules = new ArrayList<>();
        List<String> baselineDeviations = new ArrayList<>();

        if (responseTimeMs > threshold.getMaxResponseTimeMs()) {
            score += threshold.getWeightResponseTime();
            triggeredRules.add(RULE_HIGH_RESPONSE_TIME);
        }

        if (dbConnectionUsagePct > threshold.getMaxDbConnectionUsagePct()) {
            score += threshold.getWeightDbConnection();
            triggeredRules.add(RULE_HIGH_DB_CONNECTION);
        }

        if (timeoutRatePct > threshold.getMaxTimeoutRatePct()) {
            score += threshold.getWeightTimeoutRate();
            triggeredRules.add(RULE_HIGH_TIMEOUT_RATE);
        }

        if (failureRatePct > threshold.getMaxFailureRatePct()) {
            score += threshold.getWeightFailureRate();
            triggeredRules.add(RULE_HIGH_FAILURE_RATE);
        }

        boolean serviceDown = failureRatePct >= 95.0 || timeoutRatePct >= 95.0;
        if (serviceDown) {
            score = 100;
            if (!triggeredRules.contains(RULE_SERVICE_UNREACHABLE)) {
                triggeredRules.add(RULE_SERVICE_UNREACHABLE);
            }
        }

        score = Math.max(0, Math.min(100, score));

        if (baseline != null && baseline.sampleCount() >= 3) {
            compareAgainstBaseline(
                responseTimeMs,
                dbConnectionUsagePct,
                timeoutRatePct,
                failureRatePct,
                baseline,
                baselineDeviations
            );
        }

        HealthStatus status = serviceDown ? HealthStatus.DOWN : classifyScore(score);
        return new RiskEvaluationResult(score, status, List.copyOf(triggeredRules), List.copyOf(baselineDeviations));
    }

    public HealthStatus classifyScore(int score) {
        if (score >= 90) {
            return HealthStatus.CRITICAL;
        }
        if (score >= 70) {
            return HealthStatus.HIGH_RISK;
        }
        if (score >= 50) {
            return HealthStatus.MEDIUM_RISK;
        }
        if (score >= 30) {
            return HealthStatus.LOW_RISK;
        }
        return HealthStatus.HEALTHY;
    }

    private void compareAgainstBaseline(
        double responseTimeMs,
        double dbConnectionUsagePct,
        double timeoutRatePct,
        double failureRatePct,
        BaselineStatsDto baseline,
        List<String> deviations
    ) {
        if (baseline.avgResponseTimeMs() > 0 && responseTimeMs > baseline.avgResponseTimeMs() * 1.5 && responseTimeMs > 100.0) {
            deviations.add(String.format(
                "Response time %.1f ms is %.1f%% above historical baseline %.1f ms",
                responseTimeMs,
                ((responseTimeMs - baseline.avgResponseTimeMs()) / baseline.avgResponseTimeMs()) * 100.0,
                baseline.avgResponseTimeMs()
            ));
        }
        if (baseline.avgDbConnectionUsagePct() > 0 && dbConnectionUsagePct > baseline.avgDbConnectionUsagePct() * 1.4 && dbConnectionUsagePct > 40.0) {
            deviations.add(String.format(
                "DB connection pool usage %.1f%% exceeds historical baseline %.1f%%",
                dbConnectionUsagePct,
                baseline.avgDbConnectionUsagePct()
            ));
        }
        if (timeoutRatePct > Math.max(1.0, baseline.avgTimeoutRatePct() * 2.0)) {
            deviations.add(String.format(
                "Timeout rate %.2f%% surged above historical baseline %.2f%%",
                timeoutRatePct,
                baseline.avgTimeoutRatePct()
            ));
        }
        if (failureRatePct > Math.max(1.0, baseline.avgFailureRatePct() * 2.0)) {
            deviations.add(String.format(
                "Failure rate %.2f%% surged above historical baseline %.2f%%",
                failureRatePct,
                baseline.avgFailureRatePct()
            ));
        }
    }
}
