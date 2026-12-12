package com.trustflow.apimonitor.repository;

import com.trustflow.apimonitor.entity.EnvironmentType;
import com.trustflow.apimonitor.entity.HealthStatus;
import com.trustflow.apimonitor.entity.MonitoredService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MonitoredServiceRepository extends JpaRepository<MonitoredService, Long> {

    boolean existsByNameIgnoreCaseAndEnvironment(String name, EnvironmentType environment);

    boolean existsByNameIgnoreCaseAndEnvironmentAndIdNot(String name, EnvironmentType environment, Long id);

    @Query("""
        SELECT s FROM MonitoredService s
        WHERE (:search IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(s.serviceUrl) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:environment IS NULL OR s.environment = :environment)
          AND (:status IS NULL OR s.healthStatus = :status)
        ORDER BY s.currentRiskScore DESC, s.name ASC
        """)
    List<MonitoredService> searchServices(
        @Param("search") String search,
        @Param("environment") EnvironmentType environment,
        @Param("status") HealthStatus status
    );

    List<MonitoredService> findAllByOrderByCurrentRiskScoreDesc();
}
