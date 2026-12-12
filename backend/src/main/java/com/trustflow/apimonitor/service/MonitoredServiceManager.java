package com.trustflow.apimonitor.service;

import com.trustflow.apimonitor.dto.service.ServiceRequest;
import com.trustflow.apimonitor.dto.service.ServiceResponse;
import com.trustflow.apimonitor.entity.EnvironmentType;
import com.trustflow.apimonitor.entity.HealthStatus;
import com.trustflow.apimonitor.entity.MonitoredService;
import com.trustflow.apimonitor.exception.DuplicateResourceException;
import com.trustflow.apimonitor.exception.ResourceNotFoundException;
import com.trustflow.apimonitor.repository.MonitoredServiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MonitoredServiceManager {

    private final MonitoredServiceRepository serviceRepository;

    @Transactional(readOnly = true)
    public List<ServiceResponse> searchServices(String search, EnvironmentType environment, HealthStatus status) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        return serviceRepository.searchServices(cleanSearch, environment, status)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public ServiceResponse getServiceById(Long id) {
        return toResponse(getEntityById(id));
    }

    @Transactional(readOnly = true)
    public MonitoredService getEntityById(Long id) {
        return serviceRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Service not found with id: " + id));
    }

    @Transactional
    public ServiceResponse createService(ServiceRequest request) {
        String cleanName = request.name().trim();
        if (serviceRepository.existsByNameIgnoreCaseAndEnvironment(cleanName, request.environment())) {
            throw new DuplicateResourceException(
                "Service '" + cleanName + "' already exists in environment " + request.environment()
            );
        }

        MonitoredService service = MonitoredService.builder()
            .name(cleanName)
            .serviceUrl(request.serviceUrl().trim())
            .environment(request.environment())
            .description(request.description() != null ? request.description().trim() : null)
            .healthStatus(HealthStatus.HEALTHY)
            .currentRiskScore(0)
            .build();

        return toResponse(serviceRepository.save(service));
    }

    @Transactional
    public ServiceResponse updateService(Long id, ServiceRequest request) {
        MonitoredService existing = getEntityById(id);
        String cleanName = request.name().trim();

        if (serviceRepository.existsByNameIgnoreCaseAndEnvironmentAndIdNot(cleanName, request.environment(), id)) {
            throw new DuplicateResourceException(
                "Another service named '" + cleanName + "' already exists in environment " + request.environment()
            );
        }

        existing.setName(cleanName);
        existing.setServiceUrl(request.serviceUrl().trim());
        existing.setEnvironment(request.environment());
        existing.setDescription(request.description() != null ? request.description().trim() : null);

        return toResponse(serviceRepository.save(existing));
    }

    @Transactional
    public void deleteService(Long id) {
        MonitoredService existing = getEntityById(id);
        serviceRepository.delete(existing);
    }

    public ServiceResponse toResponse(MonitoredService s) {
        return new ServiceResponse(
            s.getId(),
            s.getName(),
            s.getServiceUrl(),
            s.getEnvironment(),
            s.getDescription(),
            s.getHealthStatus(),
            s.getCurrentRiskScore(),
            s.getLatestResponseTimeMs(),
            s.getLatestDbConnectionUsagePct(),
            s.getLatestTimeoutRatePct(),
            s.getLatestFailureRatePct(),
            s.getLastMonitoredAt(),
            s.getCreatedAt(),
            s.getUpdatedAt()
        );
    }
}
