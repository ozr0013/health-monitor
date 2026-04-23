package com.omar.healthmonitor.dto;

import com.omar.healthmonitor.entity.MonitoredService;

import java.time.LocalDateTime;

public record ServiceStatusDto(
    Long id,
    String name,
    String url,
    String description,
    String status,
    Long lastResponseTimeMs,
    LocalDateTime lastCheckedAt,
    long p50,
    long p95,
    long p99,
    double uptimePercent
) {
    public static ServiceStatusDto from(MonitoredService s, long p50, long p95, long p99, double uptime) {
        return new ServiceStatusDto(
            s.getId(), s.getName(), s.getUrl(), s.getDescription(),
            s.getStatus().name(), s.getLastResponseTimeMs(),
            s.getLastCheckedAt(), p50, p95, p99, uptime
        );
    }
}
