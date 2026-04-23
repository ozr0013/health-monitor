package com.omar.healthmonitor.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * An incident triggered when a service exceeds the consecutive failure threshold.
 */
@Entity
@Table(name = "incidents")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false)
    private MonitoredService service;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private IncidentStatus status = IncidentStatus.OPEN;

    private String title;
    private String description;

    @CreatedDate
    private LocalDateTime startedAt;

    private LocalDateTime resolvedAt;

    public enum IncidentStatus { OPEN, INVESTIGATING, RESOLVED }
}
