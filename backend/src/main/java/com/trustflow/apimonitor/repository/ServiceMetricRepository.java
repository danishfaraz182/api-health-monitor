package com.trustflow.apimonitor.repository;

import com.trustflow.apimonitor.entity.ServiceMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ServiceMetricRepository extends JpaRepository<ServiceMetric, Long> {

    List<ServiceMetric> findByServiceIdAndRecordedAtAfterOrderByRecordedAtAsc(Long serviceId, Instant after);

    List<ServiceMetric> findTop50ByServiceIdOrderByRecordedAtDesc(Long serviceId);

    Optional<ServiceMetric> findTop1ByServiceIdOrderByRecordedAtDesc(Long serviceId);

    List<ServiceMetric> findByRecordedAtAfterOrderByRecordedAtAsc(Instant after);

    @Query("""
        SELECT AVG(m.responseTimeMs), AVG(m.dbConnectionUsagePct), AVG(m.timeoutRatePct), AVG(m.failureRatePct), COUNT(m)
        FROM ServiceMetric m
        WHERE m.service.id = :serviceId AND m.recordedAt >= :since
        """)
    List<Object[]> findBaselineStats(@Param("serviceId") Long serviceId, @Param("since") Instant since);
}
