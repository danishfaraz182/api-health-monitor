package com.trustflow.apimonitor.config;

import com.trustflow.apimonitor.dto.metric.MetricIngestionRequest;
import com.trustflow.apimonitor.entity.EnvironmentType;
import com.trustflow.apimonitor.entity.MonitoredService;
import com.trustflow.apimonitor.entity.Role;
import com.trustflow.apimonitor.entity.User;
import com.trustflow.apimonitor.repository.MonitoredServiceRepository;
import com.trustflow.apimonitor.repository.UserRepository;
import com.trustflow.apimonitor.service.MetricsService;
import com.trustflow.apimonitor.service.ThresholdService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final MonitoredServiceRepository serviceRepository;
    private final ThresholdService thresholdService;
    private final MetricsService metricsService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.admin-email:admin@trustflow.io}")
    private String adminEmail;

    @Value("${app.seed.admin-password:Admin@12345}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        thresholdService.getActiveThresholdEntity();

        if (!seedEnabled) {
            return;
        }

        seedUsers();
        seedInitialServicesAndDemoTelemetry();
    }

    private void seedUsers() {
        if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
            userRepository.save(User.builder()
                .fullName("Platform Administrator")
                .email(adminEmail.toLowerCase())
                .passwordHash(passwordEncoder.encode(adminPassword))
                .role(Role.ADMIN)
                .active(true)
                .build());
            log.info("Seeded default ADMIN user: {}", adminEmail);
        }

        String demoAnalyst = "analyst@trustflow.io";
        if (!userRepository.existsByEmailIgnoreCase(demoAnalyst)) {
            userRepository.save(User.builder()
                .fullName("SRE Analyst")
                .email(demoAnalyst)
                .passwordHash(passwordEncoder.encode("User@12345"))
                .role(Role.USER)
                .active(true)
                .build());
            log.info("Seeded default USER account: {}", demoAnalyst);
        }
    }

    private void seedInitialServicesAndDemoTelemetry() {
        if (serviceRepository.count() > 0) {
            return;
        }

        List<MonitoredService> seededServices = serviceRepository.saveAll(List.of(
            MonitoredService.builder()
                .name("Auth Gateway API")
                .serviceUrl("https://api.internal.trustflow.io/auth/health")
                .environment(EnvironmentType.PRODUCTION)
                .description("Handles OAuth2 token issuance, session validation, and RBAC checks.")
                .build(),
            MonitoredService.builder()
                .name("Payment Processing Service")
                .serviceUrl("https://api.internal.trustflow.io/payments/health")
                .environment(EnvironmentType.PRODUCTION)
                .description("Processes card settlements, refunds, and ledger commits.")
                .build(),
            MonitoredService.builder()
                .name("Order Fulfillment API")
                .serviceUrl("https://api.internal.trustflow.io/orders/health")
                .environment(EnvironmentType.PRODUCTION)
                .description("Coordinates order state transitions and warehouse dispatch.")
                .build(),
            MonitoredService.builder()
                .name("Search & Catalog Indexer")
                .serviceUrl("https://staging.internal.trustflow.io/search/health")
                .environment(EnvironmentType.STAGING)
                .description("Full-text catalog indexing and faceted query service.")
                .build(),
            MonitoredService.builder()
                .name("Notification Dispatcher")
                .serviceUrl("https://dev.internal.trustflow.io/notify/health")
                .environment(EnvironmentType.DEVELOPMENT)
                .description("Asynchronous email, webhook, and alert routing pipeline.")
                .build()
        ));

        Instant now = Instant.now();
        // Seed baseline history + initial realistic demo state clearly flagged as simulated
        for (MonitoredService svc : seededServices) {
            for (int step = 6; step >= 1; step--) {
                Instant ts = now.minus(step * 20L, ChronoUnit.MINUTES);
                metricsService.ingestMetric(svc.getId(), buildBaselinePoint(svc.getName(), step, ts));
            }
        }
        log.info("Seeded {} initial services with simulated baseline telemetry.", seededServices.size());
    }

    private MetricIngestionRequest buildBaselinePoint(String serviceName, int stepBack, Instant ts) {
        if (serviceName.contains("Payment") && stepBack == 1) {
            return new MetricIngestionRequest(890.0, 91.5, 8.2, 6.4, 420L, true, ts);
        }
        if (serviceName.contains("Order") && stepBack == 1) {
            return new MetricIngestionRequest(615.0, 84.0, 2.8, 3.1, 310L, true, ts);
        }
        if (serviceName.contains("Search") && stepBack == 1) {
            return new MetricIngestionRequest(540.0, 63.0, 1.9, 1.5, 210L, true, ts);
        }
        return new MetricIngestionRequest(
            145.0 + (stepBack * 8.0),
            42.0 + (stepBack * 1.5),
            0.4,
            0.3,
            350L,
            true,
            ts
        );
    }
}
