package com.omar.healthmonitor.repository;

import com.omar.healthmonitor.entity.HealthCheck;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface HealthCheckRepository extends JpaRepository<HealthCheck, Long> {

    Page<HealthCheck> findByServiceIdOrderByCheckedAtDesc(Long serviceId, Pageable pageable);

    @Query("SELECT h.responseTimeMs FROM HealthCheck h WHERE h.service.id = :serviceId " +
           "AND h.success = true ORDER BY h.responseTimeMs ASC")
    List<Long> findResponseTimesForPercentile(@Param("serviceId") Long serviceId, Pageable pageable);

    @Query("SELECT COUNT(h) FROM HealthCheck h WHERE h.service.id = :serviceId AND h.success = true")
    long countSuccessful(@Param("serviceId") Long serviceId);

    @Query("SELECT COUNT(h) FROM HealthCheck h WHERE h.service.id = :serviceId")
    long countTotal(@Param("serviceId") Long serviceId);
}
