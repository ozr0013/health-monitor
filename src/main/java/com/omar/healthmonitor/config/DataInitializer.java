package com.omar.healthmonitor.config;

import com.omar.healthmonitor.entity.MonitoredService;
import com.omar.healthmonitor.repository.MonitoredServiceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private final MonitoredServiceRepository serviceRepository;

    public DataInitializer(MonitoredServiceRepository serviceRepository) {
        this.serviceRepository = serviceRepository;
    }

    @Override
    public void run(String... args) {
        log.info("Seeding health monitor database...");

        serviceRepository.save(MonitoredService.builder()
            .name("Google").url("https://www.google.com")
            .description("Google Search - external connectivity check").build());
        serviceRepository.save(MonitoredService.builder()
            .name("GitHub").url("https://github.com")
            .description("GitHub - code hosting platform").build());
        serviceRepository.save(MonitoredService.builder()
            .name("httpbin").url("https://httpbin.org/get")
            .description("httpbin.org - HTTP testing service").build());
        serviceRepository.save(MonitoredService.builder()
            .name("Example API").url("https://jsonplaceholder.typicode.com/posts/1")
            .description("JSONPlaceholder - fake REST API for testing").build());
        serviceRepository.save(MonitoredService.builder()
            .name("Bad Endpoint").url("https://this-domain-does-not-exist-xyz.com")
            .description("Test endpoint - expected to fail").build());

        log.info("Seeded 5 monitored services");
    }
}
