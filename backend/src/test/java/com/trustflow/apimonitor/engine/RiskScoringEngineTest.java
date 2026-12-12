package com.trustflow.apimonitor.engine;

import com.trustflow.apimonitor.dto.metric.BaselineStatsDto;
import com.trustflow.apimonitor.entity.HealthStatus;
import com.trustflow.apimonitor.entity.RiskThreshold;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RiskScoringEngineTest {

    private RiskScoringEngine engine;
    private RiskThreshold defaultThreshold;

    @BeforeEach
    void setUp() {
        engine = new RiskScoringEngine();
        defaultThreshold = RiskThreshold.builder()
            .configName("Default")
            .maxResponseTimeMs(500.0)
            .maxDbConnectionUsagePct(80.0)
            .maxTimeoutRatePct(5.0)
            .maxFailureRatePct(5.0)
            .weightResponseTime(25)
            .weightDbConnection(25)
            .weightTimeoutRate(30)
            .weightFailureRate(20)
            .incidentRiskThreshold(50)
            .criticalRiskThreshold(90)
            .active(true)
            .build();
    }

    @Test
    void evaluate_returnsHealthyWhenAllMetricsWithinThresholds() {
        RiskEvaluationResult result = engine.evaluate(
            180.0, 45.0, 0.5, 0.2,
            defaultThreshold,
            new BaselineStatsDto(175.0, 44.0, 0.4, 0.2, 10L)
        );

        assertThat(result.riskScore()).isZero();
        assertThat(result.healthStatus()).isEqualTo(HealthStatus.HEALTHY);
        assertThat(result.triggeredRules()).isEmpty();
    }

    @Test
    void evaluate_scoresIndividualAndCombinedRulesDeterministically() {
        RiskEvaluationResult singleRule = engine.evaluate(
            750.0, 40.0, 1.0, 1.0,
            defaultThreshold,
            null
        );
        assertThat(singleRule.riskScore()).isEqualTo(25);
        assertThat(singleRule.healthStatus()).isEqualTo(HealthStatus.HEALTHY);
        assertThat(singleRule.triggeredRules()).containsExactly(RiskScoringEngine.RULE_HIGH_RESPONSE_TIME);

        RiskEvaluationResult mediumRisk = engine.evaluate(
            750.0, 88.0, 1.0, 1.0,
            defaultThreshold,
            null
        );
        assertThat(mediumRisk.riskScore()).isEqualTo(50);
        assertThat(mediumRisk.healthStatus()).isEqualTo(HealthStatus.MEDIUM_RISK);
        assertThat(mediumRisk.triggeredRules()).containsExactlyInAnyOrder(
            RiskScoringEngine.RULE_HIGH_RESPONSE_TIME,
            RiskScoringEngine.RULE_HIGH_DB_CONNECTION
        );

        RiskEvaluationResult critical = engine.evaluate(
            920.0, 92.0, 9.0, 8.0,
            defaultThreshold,
            null
        );
        assertThat(critical.riskScore()).isEqualTo(100);
        assertThat(critical.healthStatus()).isEqualTo(HealthStatus.CRITICAL);
        assertThat(critical.triggeredRules()).hasSize(4);
    }

    @Test
    void evaluate_marksServiceDownWhenFailureOrTimeoutExtreme() {
        RiskEvaluationResult downResult = engine.evaluate(
            1200.0, 10.0, 2.0, 98.0,
            defaultThreshold,
            null
        );
        assertThat(downResult.riskScore()).isEqualTo(100);
        assertThat(downResult.healthStatus()).isEqualTo(HealthStatus.DOWN);
        assertThat(downResult.triggeredRules()).contains(RiskScoringEngine.RULE_SERVICE_UNREACHABLE);
    }

    @Test
    void evaluate_detectsHistoricalBaselineDeviations() {
        BaselineStatsDto baseline = new BaselineStatsDto(120.0, 30.0, 0.2, 0.1, 15L);
        RiskEvaluationResult result = engine.evaluate(
            350.0, 55.0, 0.3, 0.2,
            defaultThreshold,
            baseline
        );

        assertThat(result.baselineDeviations()).isNotEmpty();
        assertThat(result.baselineDeviations().get(0)).contains("above historical baseline");
    }
}
