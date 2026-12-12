package com.trustflow.apimonitor.service;

import com.trustflow.apimonitor.dto.dashboard.DashboardOverviewDto;
import com.trustflow.apimonitor.dto.dashboard.RiskBucketDto;
import com.trustflow.apimonitor.dto.dashboard.TrendPointDto;
import com.trustflow.apimonitor.dto.incident.IncidentResponse;
import com.trustflow.apimonitor.dto.service.ServiceResponse;
import com.trustflow.apimonitor.entity.HealthStatus;
import com.trustflow.apimonitor.entity.IncidentStatus;
import com.trustflow.apimonitor.entity.MonitoredService;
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
public class DashboardService {

    private static final DateTimeFormatter BUCKET_FORMATTER =
        DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneOffset.UTC);

    private final MonitoredServiceRepository serviceRepository;
    private final ServiceMetricRepository metricRepository;
    private final IncidentRepository incidentRepository;
    private final MonitoredServiceManager serviceManager;
    private final IncidentService incidentService;
    private final RiskAnalyticsService riskAnalyticsService;

    @Transactional(readOnly = true)
    public DashboardOverviewDto getOverview() {
        List<MonitoredService> services = serviceRepository.findAllByOrderByCurrentRiskScoreDesc();
        long total = services.size();
        long healthy = services.stream().filter(s -> s.getHealthStatus() == HealthStatus.HEALTHY).count();
        long warning = services.stream().filter(s ->
            s.getHealthStatus() == HealthStatus.LOW_RISK
                || s.getHealthStatus() == HealthStatus.MEDIUM_RISK
                || s.getHealthStatus() == HealthStatus.HIGH_RISK
        ).count();
        long critical = services.stream().filter(s -> s.getHealthStatus() == HealthStatus.CRITICAL).count();
        long down = services.stream().filter(s -> s.getHealthStatus() == HealthStatus.DOWN).count();
        long openIncidents = incidentRepository.countByStatusIn(List.of(IncidentStatus.OPEN, IncidentStatus.INVESTIGATING));

        double avgRisk = services.isEmpty()
            ? 0.0
            : round2(services.stream().mapToInt(MonitoredService::getCurrentRiskScore).average().orElse(0.0));

        HealthStatus overallHealth = determineOverallHealth(down, critical, warning);

        Instant latestActivity = services.stream()
            .map(MonitoredService::getLastMonitoredAt)
            .filter(Objects::nonNull)
            .max(Instant::compareTo)
            .orElse(null);

        Instant since = Instant.now().minus(24, ChronoUnit.HOURS);
        List<ServiceMetric> recentMetrics = metricRepository.findByRecordedAtAfterOrderByRecordedAtAsc(since);
        boolean containsSimulated = recentMetrics.stream().anyMatch(ServiceMetric::isSimulated);

        List<TrendPointDto> trend = buildMetricsTrend(recentMetrics);
        List<RiskBucketDto> distribution = riskAnalyticsService.buildRiskDistributionFromServices(services);

        return new DashboardOverviewDto(
            total,
            healthy,
            warning,
            critical,
            down,
            openIncidents,
            overallHealth,
            avgRisk,
            Instant.now(),
            latestActivity,
            containsSimulated,
            trend,
            distribution
        );
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> getDashboardServices() {
        return serviceRepository.findAllByOrderByCurrentRiskScoreDesc()
            .stream()
            .map(serviceManager::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> getRecentIncidents() {
        return incidentRepository.findTop10ByOrderByCreatedAtDesc()
            .stream()
            .map(i -> incidentService.toResponse(i, false))
            .toList();
    }

    private HealthStatus determineOverallHealth(long down, long critical, long warning) {
        if (down > 0) {
            return HealthStatus.DOWN;
        }
        if (critical > 0) {
            return HealthStatus.CRITICAL;
        }
        if (warning > 0) {
            return HealthStatus.MEDIUM_RISK;
        }
        return HealthStatus.HEALTHY;
    }

    private List<TrendPointDto> buildMetricsTrend(List<ServiceMetric> metrics) {
        if (metrics.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, List<ServiceMetric>> grouped = new LinkedHashMap<>();
        for (ServiceMetric m : metrics) {
            Instant bucket = m.getRecordedAt().truncatedTo(ChronoUnit.MINUTES);
            int minute = (bucket.atZone(ZoneOffset.UTC).getMinute() / 15) * 15;
            Instant aligned = bucket.atZone(ZoneOffset.UTC).withMinute(minute).withSecond(0).withNano(0).toInstant();
            String label = BUCKET_FORMATTER.format(aligned);
            grouped.computeIfAbsent(label, k -> new ArrayList<>()).add(m);
        }

        List<TrendPointDto> result = new ArrayList<>();
        for (Map.Entry<String, List<ServiceMetric>> entry : grouped.entrySet()) {
            List<ServiceMetric> list = entry.getValue();
            result.add(new TrendPointDto(
                entry.getKey(),
                round2(list.stream().mapToDouble(ServiceMetric::getResponseTimeMs).average().orElse(0.0)),
                round2(list.stream().mapToDouble(ServiceMetric::getDbConnectionUsagePct).average().orElse(0.0)),
                round2(list.stream().mapToDouble(ServiceMetric::getFailureRatePct).average().orElse(0.0)),
                round2(list.stream().mapToDouble(ServiceMetric::getTimeoutRatePct).average().orElse(0.0)),
                list.size()
            ));
        }
        return result;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
