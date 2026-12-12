package com.trustflow.apimonitor.service;

import com.trustflow.apimonitor.dto.dashboard.RiskBucketDto;
import com.trustflow.apimonitor.dto.metric.BaselineStatsDto;
import com.trustflow.apimonitor.dto.risk.RiskAssessmentDto;
import com.trustflow.apimonitor.dto.risk.RiskOverviewDto;
import com.trustflow.apimonitor.dto.risk.RiskTrendPointDto;
import com.trustflow.apimonitor.dto.risk.RuleFrequencyDto;
import com.trustflow.apimonitor.engine.RiskEvaluationResult;
import com.trustflow.apimonitor.engine.RiskScoringEngine;
import com.trustflow.apimonitor.entity.Incident;
import com.trustflow.apimonitor.entity.MonitoredService;
import com.trustflow.apimonitor.entity.RiskThreshold;
import com.trustflow.apimonitor.entity.ServiceMetric;
import com.trustflow.apimonitor.repository.IncidentRepository;
import com.trustflow.apimonitor.repository.MonitoredServiceRepository;
import com.trustflow.apimonitor.repository.ServiceMetricRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RiskAnalyticsService {

    private static final DateTimeFormatter BUCKET_FORMATTER =
        DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneOffset.UTC);

    private final MonitoredServiceManager serviceManager;
    private final MonitoredServiceRepository serviceRepository;
    private final ServiceMetricRepository metricRepository;
    private final IncidentRepository incidentRepository;
    private final ThresholdService thresholdService;
    private final MetricsService metricsService;
    private final RiskScoringEngine riskScoringEngine;

    @Transactional(readOnly = true)
    public RiskAssessmentDto getServiceRisk(Long serviceId) {
        MonitoredService service = serviceManager.getEntityById(serviceId);
        RiskThreshold threshold = thresholdService.getActiveThresholdEntity();
        return evaluateService(service, threshold);
    }

    @Transactional(readOnly = true)
    public RiskOverviewDto getRiskOverview() {
        RiskThreshold threshold = thresholdService.getActiveThresholdEntity();
        List<MonitoredService> services = serviceRepository.findAllByOrderByCurrentRiskScoreDesc();

        List<RiskAssessmentDto> assessments = services.stream()
            .map(s -> evaluateService(s, threshold))
            .toList();

        double avgRisk = assessments.isEmpty()
            ? 0.0
            : round2(assessments.stream().mapToInt(RiskAssessmentDto::riskScore).average().orElse(0.0));

        long highOrCritical = assessments.stream()
            .filter(a -> a.riskScore() >= 70)
            .count();

        List<RiskBucketDto> distribution = buildRiskDistribution(assessments);

        List<RiskAssessmentDto> mostProblematic = assessments.stream()
            .sorted(Comparator.comparingInt(RiskAssessmentDto::riskScore).reversed())
            .limit(5)
            .toList();

        List<RiskTrendPointDto> riskTrend = buildRiskTrend();
        List<RuleFrequencyDto> frequentRules = buildRuleFrequency();

        return new RiskOverviewDto(
            avgRisk,
            highOrCritical,
            distribution,
            assessments,
            mostProblematic,
            riskTrend,
            frequentRules
        );
    }

    public List<RiskBucketDto> buildRiskDistributionFromServices(List<MonitoredService> services) {
        long healthy = services.stream().filter(s -> s.getCurrentRiskScore() <= 29).count();
        long low = services.stream().filter(s -> s.getCurrentRiskScore() >= 30 && s.getCurrentRiskScore() <= 49).count();
        long medium = services.stream().filter(s -> s.getCurrentRiskScore() >= 50 && s.getCurrentRiskScore() <= 69).count();
        long high = services.stream().filter(s -> s.getCurrentRiskScore() >= 70 && s.getCurrentRiskScore() <= 89).count();
        long critical = services.stream().filter(s -> s.getCurrentRiskScore() >= 90).count();

        return List.of(
            new RiskBucketDto("0-29 (Healthy)", "HEALTHY", healthy),
            new RiskBucketDto("30-49 (Low Risk)", "LOW_RISK", low),
            new RiskBucketDto("50-69 (Medium Risk)", "MEDIUM_RISK", medium),
            new RiskBucketDto("70-89 (High Risk)", "HIGH_RISK", high),
            new RiskBucketDto("90-100 (Critical)", "CRITICAL", critical)
        );
    }

    private List<RiskBucketDto> buildRiskDistribution(List<RiskAssessmentDto> assessments) {
        long healthy = assessments.stream().filter(a -> a.riskScore() <= 29).count();
        long low = assessments.stream().filter(a -> a.riskScore() >= 30 && a.riskScore() <= 49).count();
        long medium = assessments.stream().filter(a -> a.riskScore() >= 50 && a.riskScore() <= 69).count();
        long high = assessments.stream().filter(a -> a.riskScore() >= 70 && a.riskScore() <= 89).count();
        long critical = assessments.stream().filter(a -> a.riskScore() >= 90).count();

        return List.of(
            new RiskBucketDto("0-29 (Healthy)", "HEALTHY", healthy),
            new RiskBucketDto("30-49 (Low Risk)", "LOW_RISK", low),
            new RiskBucketDto("50-69 (Medium Risk)", "MEDIUM_RISK", medium),
            new RiskBucketDto("70-89 (High Risk)", "HIGH_RISK", high),
            new RiskBucketDto("90-100 (Critical)", "CRITICAL", critical)
        );
    }

    private List<RiskTrendPointDto> buildRiskTrend() {
        Instant since = Instant.now().minus(24, ChronoUnit.HOURS);
        List<ServiceMetric> metrics = metricRepository.findByRecordedAtAfterOrderByRecordedAtAsc(since);
        if (metrics.isEmpty()) {
            return Collections.emptyList();
        }

        Map<String, List<ServiceMetric>> grouped = new LinkedHashMap<>();
        for (ServiceMetric metric : metrics) {
            Instant bucket = metric.getRecordedAt().truncatedTo(ChronoUnit.MINUTES);
            int minute = (bucket.atZone(ZoneOffset.UTC).getMinute() / 15) * 15;
            Instant aligned = bucket.atZone(ZoneOffset.UTC).withMinute(minute).withSecond(0).withNano(0).toInstant();
            String label = BUCKET_FORMATTER.format(aligned);
            grouped.computeIfAbsent(label, k -> new ArrayList<>()).add(metric);
        }

        List<RiskTrendPointDto> points = new ArrayList<>();
        for (Map.Entry<String, List<ServiceMetric>> entry : grouped.entrySet()) {
            List<ServiceMetric> list = entry.getValue();
            double avg = round2(list.stream().mapToInt(ServiceMetric::getCalculatedRiskScore).average().orElse(0.0));
            int max = list.stream().mapToInt(ServiceMetric::getCalculatedRiskScore).max().orElse(0);
            points.add(new RiskTrendPointDto(entry.getKey(), avg, max, list.size()));
        }
        return points;
    }

    private List<RuleFrequencyDto> buildRuleFrequency() {
        List<Incident> incidents = incidentRepository.findAll();
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Incident incident : incidents) {
            if (incident.getTriggeredRules() == null) {
                continue;
            }
            for (String rule : incident.getTriggeredRules().split(",")) {
                String clean = rule.trim();
                if (!clean.isEmpty()) {
                    counts.merge(clean, 1L, Long::sum);
                }
            }
        }
        return counts.entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
            .map(e -> new RuleFrequencyDto(e.getKey(), e.getValue()))
            .toList();
    }

    private RiskAssessmentDto evaluateService(MonitoredService service, RiskThreshold threshold) {
        BaselineStatsDto baseline = metricsService.getBaselineStats(
            service.getId(),
            Instant.now().minus(24, ChronoUnit.HOURS)
        );
        RiskEvaluationResult evaluation = riskScoringEngine.evaluate(
            service.getLatestResponseTimeMs(),
            service.getLatestDbConnectionUsagePct(),
            service.getLatestTimeoutRatePct(),
            service.getLatestFailureRatePct(),
            threshold,
            baseline
        );
        return new RiskAssessmentDto(
            service.getId(),
            service.getName(),
            service.getEnvironment(),
            service.getLastMonitoredAt() != null ? evaluation.riskScore() : service.getCurrentRiskScore(),
            service.getLastMonitoredAt() != null ? evaluation.healthStatus() : service.getHealthStatus(),
            service.getLatestResponseTimeMs(),
            service.getLatestDbConnectionUsagePct(),
            service.getLatestTimeoutRatePct(),
            service.getLatestFailureRatePct(),
            evaluation.triggeredRules(),
            evaluation.baselineDeviations(),
            service.getLastMonitoredAt() != null ? service.getLastMonitoredAt() : service.getUpdatedAt()
        );
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
