package com.trustflow.apimonitor.service;

import com.trustflow.apimonitor.dto.threshold.ThresholdRequest;
import com.trustflow.apimonitor.dto.threshold.ThresholdResponse;
import com.trustflow.apimonitor.entity.RiskThreshold;
import com.trustflow.apimonitor.exception.BadRequestException;
import com.trustflow.apimonitor.exception.DuplicateResourceException;
import com.trustflow.apimonitor.exception.ResourceNotFoundException;
import com.trustflow.apimonitor.repository.RiskThresholdRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ThresholdService {

    private final RiskThresholdRepository thresholdRepository;

    @Transactional
    public RiskThreshold getActiveThresholdEntity() {
        return thresholdRepository.findFirstByActiveTrueOrderByIdAsc()
            .orElseGet(this::createDefaultThreshold);
    }

    @Transactional(readOnly = true)
    public List<ThresholdResponse> getAllThresholds() {
        List<RiskThreshold> all = thresholdRepository.findAll();
        return all.stream().map(this::toResponse).toList();
    }

    @Transactional
    public ThresholdResponse createThreshold(ThresholdRequest request) {
        validateThreshold(request);
        if (thresholdRepository.existsByConfigNameIgnoreCase(request.configName().trim())) {
            throw new DuplicateResourceException("Threshold configuration with this name already exists");
        }

        boolean activate = Boolean.TRUE.equals(request.active());
        if (activate) {
            deactivateAll();
        }

        RiskThreshold threshold = RiskThreshold.builder()
            .configName(request.configName().trim())
            .maxResponseTimeMs(request.maxResponseTimeMs())
            .maxDbConnectionUsagePct(request.maxDbConnectionUsagePct())
            .maxTimeoutRatePct(request.maxTimeoutRatePct())
            .maxFailureRatePct(request.maxFailureRatePct())
            .weightResponseTime(request.weightResponseTime())
            .weightDbConnection(request.weightDbConnection())
            .weightTimeoutRate(request.weightTimeoutRate())
            .weightFailureRate(request.weightFailureRate())
            .incidentRiskThreshold(request.incidentRiskThreshold())
            .criticalRiskThreshold(request.criticalRiskThreshold())
            .active(activate)
            .build();

        return toResponse(thresholdRepository.save(threshold));
    }

    @Transactional
    public ThresholdResponse updateThreshold(Long id, ThresholdRequest request) {
        validateThreshold(request);

        RiskThreshold existing = thresholdRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Threshold configuration not found with id: " + id));

        boolean activate = request.active() != null ? request.active() : existing.isActive();
        if (activate && !existing.isActive()) {
            deactivateAll();
        }

        existing.setConfigName(request.configName().trim());
        existing.setMaxResponseTimeMs(request.maxResponseTimeMs());
        existing.setMaxDbConnectionUsagePct(request.maxDbConnectionUsagePct());
        existing.setMaxTimeoutRatePct(request.maxTimeoutRatePct());
        existing.setMaxFailureRatePct(request.maxFailureRatePct());
        existing.setWeightResponseTime(request.weightResponseTime());
        existing.setWeightDbConnection(request.weightDbConnection());
        existing.setWeightTimeoutRate(request.weightTimeoutRate());
        existing.setWeightFailureRate(request.weightFailureRate());
        existing.setIncidentRiskThreshold(request.incidentRiskThreshold());
        existing.setCriticalRiskThreshold(request.criticalRiskThreshold());
        existing.setActive(activate);

        return toResponse(thresholdRepository.save(existing));
    }

    private void validateThreshold(ThresholdRequest request) {
        int weightSum = request.weightResponseTime()
            + request.weightDbConnection()
            + request.weightTimeoutRate()
            + request.weightFailureRate();
        if (weightSum != 100) {
            throw new BadRequestException("Risk scoring weights must sum to exactly 100 (current sum: " + weightSum + ")");
        }
        if (request.criticalRiskThreshold() < request.incidentRiskThreshold()) {
            throw new BadRequestException("Critical risk threshold must be greater than or equal to incident risk threshold");
        }
    }

    private void deactivateAll() {
        List<RiskThreshold> existing = thresholdRepository.findAll();
        for (RiskThreshold item : existing) {
            item.setActive(false);
        }
        thresholdRepository.saveAll(existing);
    }

    private RiskThreshold createDefaultThreshold() {
        RiskThreshold defaults = RiskThreshold.builder()
            .configName("Default Enterprise Policy")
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
        return thresholdRepository.save(defaults);
    }

    private ThresholdResponse toResponse(RiskThreshold entity) {
        return new ThresholdResponse(
            entity.getId(),
            entity.getConfigName(),
            entity.getMaxResponseTimeMs(),
            entity.getMaxDbConnectionUsagePct(),
            entity.getMaxTimeoutRatePct(),
            entity.getMaxFailureRatePct(),
            entity.getWeightResponseTime(),
            entity.getWeightDbConnection(),
            entity.getWeightTimeoutRate(),
            entity.getWeightFailureRate(),
            entity.getIncidentRiskThreshold(),
            entity.getCriticalRiskThreshold(),
            entity.isActive(),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}
