package com.omar.healthmonitor.repository;

import com.omar.healthmonitor.entity.MonitoredService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MonitoredServiceRepository extends JpaRepository<MonitoredService, Long> {
    List<MonitoredService> findByEnabledTrue();
    boolean existsByName(String name);
}
