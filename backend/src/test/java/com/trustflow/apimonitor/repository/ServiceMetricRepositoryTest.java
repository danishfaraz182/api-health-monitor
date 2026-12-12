package com.trustflow.apimonitor.repository;

import com.trustflow.apimonitor.entity.EnvironmentType;
import com.trustflow.apimonitor.entity.HealthStatus;
import com.trustflow.apimonitor.entity.MonitoredService;
import com.trustflow.apimonitor.entity.ServiceMetric;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class ServiceMetricRepositoryTest {

    @Autowired
    private MonitoredServiceRepository serviceRepository;

    @Autowired
    private ServiceMetricRepository metricRepository;

    @Test
    void searchServicesAndComputeBaselineStats() {
        MonitoredService svc = serviceRepository.save(MonitoredService.builder()
            .name("Checkout API")
            .serviceUrl("https://api.example.com/checkout")
            .environment(EnvironmentType.PRODUCTION)
            .healthStatus(HealthStatus.HEALTHY)
            .currentRiskScore(10)
            .build());

        Instant now = Instant.now();
        metricRepository.save(ServiceMetric.builder()
            .service(svc)
            .responseTimeMs(200.0)
            .dbConnectionUsagePct(40.0)
            .timeoutRatePct(0.5)
            .failureRatePct(0.5)
            .requestCount(100L)
            .calculatedRiskScore(0)
            .healthStatus(HealthStatus.HEALTHY)
            .recordedAt(now.minus(10, ChronoUnit.MINUTES))
            .build());

        metricRepository.save(ServiceMetric.builder()
            .service(svc)
            .responseTimeMs(400.0)
            .dbConnectionUsagePct(60.0)
            .timeoutRatePct(1.5)
            .failureRatePct(1.5)
            .requestCount(150L)
            .calculatedRiskScore(0)
            .healthStatus(HealthStatus.HEALTHY)
            .recordedAt(now.minus(5, ChronoUnit.MINUTES))
            .build());

        List<MonitoredService> found = serviceRepository.searchServices("checkout", EnvironmentType.PRODUCTION, null);
        assertThat(found).hasSize(1);

        List<Object[]> stats = metricRepository.findBaselineStats(svc.getId(), now.minus(1, ChronoUnit.HOURS));
        assertThat(stats).hasSize(1);
        Object[] row = stats.get(0);
        assertThat(((Number) row[0]).doubleValue()).isEqualTo(300.0);
        assertThat(((Number) row[1]).doubleValue()).isEqualTo(50.0);
        assertThat(((Number) row[4]).longValue()).isEqualTo(2L);
    }
}
