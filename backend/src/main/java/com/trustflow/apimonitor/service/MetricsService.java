package com.trustflow.apimonitor.service;

import com.trustflow.apimonitor.dto.metric.BaselineStatsDto;
import com.trustflow.apimonitor.dto.metric.MetricHistoryResponse;
import com.trustflow.apimonitor.dto.metric.MetricIngestionRequest;
import com.trustflow.apimonitor.dto.metric.MetricResponse;
import com.trustflow.apimonitor.engine.IncidentGeneratorEngine;
import com.trustflow.apimonitor.engine.RiskEvaluationResult;
import com.trustflow.apimonitor.engine.RiskScoringEngine;
import com.trustflow.apimonitor.entity.Incident;
import com.trustflow.apimonitor.entity.MonitoredService;
import com.trustflow.apimonitor.entity.RiskThreshold;
import com.trustflow.apimonitor.entity.ServiceMetric;
import com.trustflow.apimonitor.exception.BadRequestException;
import com.trustflow.apimonitor.repository.MonitoredServiceRepository;
import com.trustflow.apimonitor.repository.ServiceMetricRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MetricsService {

    private final MonitoredServiceManager serviceManager;
    private final MonitoredServiceRepository serviceRepository;
    private final ServiceMetricRepository metricRepository;
    private final ThresholdService thresholdService;
    private final RiskScoringEngine riskScoringEngine;
    private final IncidentGeneratorEngine incidentGeneratorEngine;

    @Transactional
    public MetricResponse ingestMetric(Long serviceId, MetricIngestionRequest request) {
        MonitoredService service = serviceManager.getEntityById(serviceId);
        RiskThreshold threshold = thresholdService.getActiveThresholdEntity();

        Instant recordedAt = request.recordedAt() != null ? request.recordedAt() : Instant.now();
        boolean simulated = Boolean.TRUE.equals(request.simulated());
        long reqCount = request.requestCount() != null ? request.requestCount() : 0L;

        BaselineStatsDto baseline = getBaselineStats(serviceId, recordedAt.minus(24, ChronoUnit.HOURS));

        RiskEvaluationResult evaluation = riskScoringEngine.evaluate(
            request.responseTimeMs(),
            request.dbConnectionUsagePct(),
            request.timeoutRatePct(),
            request.failureRatePct(),
            threshold,
            baseline
        );

        ServiceMetric metric = ServiceMetric.builder()
            .service(service)
            .responseTimeMs(request.responseTimeMs())
            .dbConnectionUsagePct(request.dbConnectionUsagePct())
            .timeoutRatePct(request.timeoutRatePct())
            .failureRatePct(request.failureRatePct())
            .requestCount(reqCount)
            .calculatedRiskScore(evaluation.riskScore())
            .healthStatus(evaluation.healthStatus())
            .simulated(simulated)
            .recordedAt(recordedAt)
            .build();

        ServiceMetric savedMetric = metricRepository.save(metric);

        service.setLatestResponseTimeMs(request.responseTimeMs());
        service.setLatestDbConnectionUsagePct(request.dbConnectionUsagePct());
        service.setLatestTimeoutRatePct(request.timeoutRatePct());
        service.setLatestFailureRatePct(request.failureRatePct());
        service.setCurrentRiskScore(evaluation.riskScore());
        service.setHealthStatus(evaluation.healthStatus());
        service.setLastMonitoredAt(recordedAt);
        serviceRepository.save(service);

        Optional<Incident> incident = incidentGeneratorEngine.evaluateAndGenerateIncident(
            service,
            request.responseTimeMs(),
            request.dbConnectionUsagePct(),
            request.timeoutRatePct(),
            request.failureRatePct(),
            simulated,
            threshold,
            baseline,
            evaluation
        );

        return new MetricResponse(
            savedMetric.getId(),
            service.getId(),
            service.getName(),
            savedMetric.getResponseTimeMs(),
            savedMetric.getDbConnectionUsagePct(),
            savedMetric.getTimeoutRatePct(),
            savedMetric.getFailureRatePct(),
            savedMetric.getRequestCount(),
            savedMetric.getCalculatedRiskScore(),
            savedMetric.getHealthStatus(),
            savedMetric.isSimulated(),
            savedMetric.getRecordedAt(),
            evaluation.triggeredRules(),
            incident.map(Incident::getId).orElse(null)
        );
    }

    @Transactional(readOnly = true)
    public List<MetricResponse> getLatestMetrics(Long serviceId) {
        MonitoredService service = serviceManager.getEntityById(serviceId);
        List<ServiceMetric> recent = metricRepository.findTop50ByServiceIdOrderByRecordedAtDesc(serviceId);
        return recent.stream()
            .map(m -> toResponse(m, service.getName()))
            .toList();
    }

    @Transactional(readOnly = true)
    public MetricHistoryResponse getMetricHistory(Long serviceId, String range) {
        MonitoredService service = serviceManager.getEntityById(serviceId);
        String normalizedRange = (range == null || range.isBlank()) ? "24h" : range.trim().toLowerCase();
        Instant since = resolveRangeStart(normalizedRange);

        List<ServiceMetric> metrics = metricRepository.findByServiceIdAndRecordedAtAfterOrderByRecordedAtAsc(serviceId, since);
        BaselineStatsDto baseline = getBaselineStats(serviceId, since);

        List<MetricResponse> items = metrics.stream()
            .map(m -> toResponse(m, service.getName()))
            .toList();

        return new MetricHistoryResponse(
            service.getId(),
            service.getName(),
            normalizedRange,
            baseline,
            items
        );
    }

    @Transactional(readOnly = true)
    public BaselineStatsDto getBaselineStats(Long serviceId, Instant since) {
        List<Object[]> rows = metricRepository.findBaselineStats(serviceId, since);
        if (rows == null || rows.isEmpty()) {
            return new BaselineStatsDto(0.0, 0.0, 0.0, 0.0, 0L);
        }
        Object[] row = rows.get(0);
        long count = row[4] != null ? ((Number) row[4]).longValue() : 0L;
        if (count == 0L) {
            return new BaselineStatsDto(0.0, 0.0, 0.0, 0.0, 0L);
        }
        return new BaselineStatsDto(
            round2(asDouble(row[0])),
            round2(asDouble(row[1])),
            round2(asDouble(row[2])),
            round2(asDouble(row[3])),
            count
        );
    }

    private Instant resolveRangeStart(String range) {
        Instant now = Instant.now();
        return switch (range) {
            case "1h" -> now.minus(1, ChronoUnit.HOURS);
            case "24h" -> now.minus(24, ChronoUnit.HOURS);
            case "7d" -> now.minus(7, ChronoUnit.DAYS);
            case "30d" -> now.minus(30, ChronoUnit.DAYS);
            default -> throw new BadRequestException("Unsupported time range '" + range + "'. Allowed: 1h, 24h, 7d, 30d");
        };
    }

    private MetricResponse toResponse(ServiceMetric m, String serviceName) {
        return new MetricResponse(
            m.getId(),
            m.getService().getId(),
            serviceName,
            m.getResponseTimeMs(),
            m.getDbConnectionUsagePct(),
            m.getTimeoutRatePct(),
            m.getFailureRatePct(),
            m.getRequestCount(),
            m.getCalculatedRiskScore(),
            m.getHealthStatus(),
            m.isSimulated(),
            m.getRecordedAt(),
            Collections.emptyList(),
            null
        );
    }

    private double asDouble(Object val) {
        return val != null ? ((Number) val).doubleValue() : 0.0;
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
