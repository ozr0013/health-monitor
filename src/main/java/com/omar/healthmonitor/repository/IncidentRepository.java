package com.omar.healthmonitor.repository;

import com.omar.healthmonitor.entity.Incident;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
    List<Incident> findTop20ByOrderByStartedAtDesc();
    Optional<Incident> findByServiceIdAndStatus(Long serviceId, Incident.IncidentStatus status);
    List<Incident> findByServiceIdOrderByStartedAtDesc(Long serviceId);
}
