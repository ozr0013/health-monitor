package com.omar.healthmonitor.dto;

import com.omar.healthmonitor.entity.Incident;

import java.time.LocalDateTime;

public record IncidentDto(
    Long id, String serviceName, String title, String description,
    String status, LocalDateTime startedAt, LocalDateTime resolvedAt
) {
    public static IncidentDto from(Incident i) {
        return new IncidentDto(i.getId(), i.getService().getName(),
            i.getTitle(), i.getDescription(), i.getStatus().name(),
            i.getStartedAt(), i.getResolvedAt());
    }
}
