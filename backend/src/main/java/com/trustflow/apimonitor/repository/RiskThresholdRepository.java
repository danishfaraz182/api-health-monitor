package com.trustflow.apimonitor.repository;

import com.trustflow.apimonitor.entity.RiskThreshold;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RiskThresholdRepository extends JpaRepository<RiskThreshold, Long> {
    Optional<RiskThreshold> findFirstByActiveTrueOrderByIdAsc();
    boolean existsByConfigNameIgnoreCase(String configName);
}
