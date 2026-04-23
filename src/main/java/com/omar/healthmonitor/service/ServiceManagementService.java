package com.omar.healthmonitor.service;

import com.omar.healthmonitor.dto.AddServiceRequest;
import com.omar.healthmonitor.entity.MonitoredService;
import com.omar.healthmonitor.exception.ResourceNotFoundException;
import com.omar.healthmonitor.repository.MonitoredServiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ServiceManagementService {

    private final MonitoredServiceRepository serviceRepo;

    public ServiceManagementService(MonitoredServiceRepository serviceRepo) {
        this.serviceRepo = serviceRepo;
    }

    public MonitoredService addService(AddServiceRequest req) {
        return serviceRepo.save(MonitoredService.builder()
            .name(req.name()).url(req.url()).description(req.description()).build());
    }

    public void removeService(Long id) {
        MonitoredService service = serviceRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Service not found: " + id));
        service.setEnabled(false);
        serviceRepo.save(service);
    }

    public List<MonitoredService> getAllServices() {
        return serviceRepo.findByEnabledTrue();
    }
}
