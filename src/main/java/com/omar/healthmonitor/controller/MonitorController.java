package com.omar.healthmonitor.controller;

import com.omar.healthmonitor.dto.AddServiceRequest;
import com.omar.healthmonitor.dto.IncidentDto;
import com.omar.healthmonitor.dto.ServiceStatusDto;
import com.omar.healthmonitor.entity.MonitoredService;
import com.omar.healthmonitor.repository.IncidentRepository;
import com.omar.healthmonitor.service.MonitoringService;
import com.omar.healthmonitor.service.ServiceManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Health Monitor")
public class MonitorController {

    private final MonitoringService monitoringService;
    private final ServiceManagementService managementService;
    private final IncidentRepository incidentRepository;

    public MonitorController(MonitoringService monitoringService,
                              ServiceManagementService managementService,
                              IncidentRepository incidentRepository) {
        this.monitoringService = monitoringService;
        this.managementService = managementService;
        this.incidentRepository = incidentRepository;
    }

    @GetMapping("/services")
    @Operation(summary = "Get all monitored services with current status")
    public List<ServiceStatusDto> getAllServices() {
        return monitoringService.getAllServiceStatuses();
    }

    @GetMapping("/services/{id}")
    @Operation(summary = "Get service status by ID")
    public ServiceStatusDto getService(@PathVariable Long id) {
        return monitoringService.getServiceStatus(id);
    }

    @PostMapping("/services")
    @Operation(summary = "Add a new service to monitor")
    public ResponseEntity<MonitoredService> addService(@Valid @RequestBody AddServiceRequest req) {
        return ResponseEntity.ok(managementService.addService(req));
    }

    @DeleteMapping("/services/{id}")
    @Operation(summary = "Remove a monitored service")
    public ResponseEntity<Void> removeService(@PathVariable Long id) {
        managementService.removeService(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/incidents")
    @Operation(summary = "Get recent incidents")
    public List<IncidentDto> getIncidents() {
        return incidentRepository.findTop20ByOrderByStartedAtDesc().stream()
            .map(IncidentDto::from).toList();
    }

    @PostMapping("/check")
    @Operation(summary = "Trigger immediate health check for all services")
    public ResponseEntity<List<ServiceStatusDto>> triggerCheck() {
        monitoringService.runChecks();
        return ResponseEntity.ok(monitoringService.getAllServiceStatuses());
    }
}
