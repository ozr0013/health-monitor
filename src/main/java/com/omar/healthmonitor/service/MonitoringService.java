package com.omar.healthmonitor.service;

import com.omar.healthmonitor.dto.IncidentDto;
import com.omar.healthmonitor.dto.ServiceStatusDto;
import com.omar.healthmonitor.entity.HealthCheck;
import com.omar.healthmonitor.entity.Incident;
import com.omar.healthmonitor.entity.MonitoredService;
import com.omar.healthmonitor.entity.UptimeRecord;
import com.omar.healthmonitor.repository.HealthCheckRepository;
import com.omar.healthmonitor.repository.IncidentRepository;
import com.omar.healthmonitor.repository.MonitoredServiceRepository;
import com.omar.healthmonitor.repository.UptimeRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Core monitoring service. Runs scheduled health checks, calculates percentiles,
 * detects incidents, and broadcasts real-time updates over WebSocket.
 */
@Service
@Transactional
public class MonitoringService {

    private static final Logger log = LoggerFactory.getLogger(MonitoringService.class);

    private final MonitoredServiceRepository serviceRepo;
    private final HealthCheckRepository healthCheckRepo;
    private final IncidentRepository incidentRepo;
    private final UptimeRecordRepository uptimeRepo;
    private final SimpMessagingTemplate messaging;

    @Value("${monitor.failure-threshold:3}")
    private int failureThreshold;

    @Value("${monitor.http-timeout-ms:5000}")
    private int httpTimeoutMs;

    public MonitoringService(MonitoredServiceRepository serviceRepo,
                              HealthCheckRepository healthCheckRepo,
                              IncidentRepository incidentRepo,
                              UptimeRecordRepository uptimeRepo,
                              SimpMessagingTemplate messaging) {
        this.serviceRepo = serviceRepo;
        this.healthCheckRepo = healthCheckRepo;
        this.incidentRepo = incidentRepo;
        this.uptimeRepo = uptimeRepo;
        this.messaging = messaging;
    }

    /**
     * Runs health checks every 30 seconds (configurable via monitor.check-interval-ms).
     */
    @Scheduled(fixedRateString = "${monitor.check-interval-ms:30000}")
    public void runChecks() {
        List<MonitoredService> services = serviceRepo.findByEnabledTrue();
        log.debug("Running health checks for {} services", services.size());
        for (MonitoredService service : services) {
            checkService(service);
        }
        broadcastStatus();
    }

    private void checkService(MonitoredService service) {
        long start = System.currentTimeMillis();
        boolean success = false;
        int httpStatus = 0;
        String errorMessage = null;

        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(service.getUrl()).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(httpTimeoutMs);
            conn.setReadTimeout(httpTimeoutMs);
            conn.setInstanceFollowRedirects(true);
            httpStatus = conn.getResponseCode();
            success = httpStatus >= 200 && httpStatus < 400;
            conn.disconnect();
        } catch (Exception e) {
            errorMessage = e.getMessage();
            log.debug("Health check failed for {}: {}", service.getName(), e.getMessage());
        }

        long responseTime = System.currentTimeMillis() - start;

        healthCheckRepo.save(HealthCheck.builder()
            .service(service).success(success).httpStatus(httpStatus > 0 ? httpStatus : null)
            .responseTimeMs(responseTime).errorMessage(errorMessage).build());

        service.setLastCheckedAt(LocalDateTime.now());
        service.setLastResponseTimeMs(responseTime);

        if (success) {
            service.setConsecutiveFailures(0);
            service.setStatus(responseTime > 2000
                ? MonitoredService.ServiceStatus.DEGRADED
                : MonitoredService.ServiceStatus.HEALTHY);
            resolveOpenIncident(service);
        } else {
            service.setConsecutiveFailures(service.getConsecutiveFailures() + 1);
            service.setStatus(MonitoredService.ServiceStatus.DOWN);
            if (service.getConsecutiveFailures() >= failureThreshold) {
                openIncidentIfNotExists(service);
            }
        }
        serviceRepo.save(service);
        updateDailyUptime(service, success);
    }

    private void openIncidentIfNotExists(MonitoredService service) {
        Optional<Incident> existing = incidentRepo.findByServiceIdAndStatus(service.getId(), Incident.IncidentStatus.OPEN);
        if (existing.isEmpty()) {
            Incident incident = incidentRepo.save(Incident.builder()
                .service(service)
                .title(service.getName() + " is DOWN")
                .description("Service has failed " + service.getConsecutiveFailures() + " consecutive checks")
                .status(Incident.IncidentStatus.OPEN).build());
            log.warn("Incident opened for service: {}", service.getName());
            messaging.convertAndSend("/topic/monitor/incidents",
                List.of(IncidentDto.from(incident)));
        }
    }

    private void resolveOpenIncident(MonitoredService service) {
        incidentRepo.findByServiceIdAndStatus(service.getId(), Incident.IncidentStatus.OPEN)
            .ifPresent(incident -> {
                incident.setStatus(Incident.IncidentStatus.RESOLVED);
                incident.setResolvedAt(LocalDateTime.now());
                incidentRepo.save(incident);
                log.info("Incident resolved for service: {}", service.getName());
            });
    }

    private void updateDailyUptime(MonitoredService service, boolean success) {
        LocalDate today = LocalDate.now();
        UptimeRecord record = uptimeRepo.findByServiceIdAndDate(service.getId(), today)
            .orElseGet(() -> UptimeRecord.builder().service(service).date(today)
                .totalChecks(0).successfulChecks(0).build());
        record.setTotalChecks(record.getTotalChecks() + 1);
        if (success) record.setSuccessfulChecks(record.getSuccessfulChecks() + 1);
        record.setUptimePercent(100.0 * record.getSuccessfulChecks() / record.getTotalChecks());
        uptimeRepo.save(record);
    }

    /**
     * Broadcasts current status of all services to connected WebSocket clients.
     */
    public void broadcastStatus() {
        List<ServiceStatusDto> statuses = getAllServiceStatuses();
        messaging.convertAndSend("/topic/monitor/status", statuses);
    }

    public List<ServiceStatusDto> getAllServiceStatuses() {
        return serviceRepo.findByEnabledTrue().stream()
            .map(this::buildStatusDto).toList();
    }

    public ServiceStatusDto getServiceStatus(Long id) {
        MonitoredService service = serviceRepo.findById(id)
            .orElseThrow(() -> new com.omar.healthmonitor.exception.ResourceNotFoundException("Service not found: " + id));
        return buildStatusDto(service);
    }

    private ServiceStatusDto buildStatusDto(MonitoredService service) {
        List<Long> responseTimes = healthCheckRepo.findResponseTimesForPercentile(
            service.getId(), PageRequest.of(0, 1000));
        long p50 = percentile(responseTimes, 50);
        long p95 = percentile(responseTimes, 95);
        long p99 = percentile(responseTimes, 99);
        Double uptime = uptimeRepo.avgUptimeSince(service.getId(), LocalDate.now().minusDays(30));
        return ServiceStatusDto.from(service, p50, p95, p99, uptime != null ? uptime : 0.0);
    }

    /**
     * Calculates the Nth percentile from a sorted list of response times.
     * Uses nearest-rank method.
     */
    private long percentile(List<Long> sorted, int p) {
        if (sorted == null || sorted.isEmpty()) return 0;
        int index = (int) Math.ceil(p / 100.0 * sorted.size()) - 1;
        return sorted.get(Math.max(0, Math.min(index, sorted.size() - 1)));
    }
}
