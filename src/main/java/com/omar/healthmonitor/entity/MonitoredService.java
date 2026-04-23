package com.omar.healthmonitor.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Represents a service endpoint being monitored.
 * NOTE: Class is named MonitoredService to avoid collision with Spring's @Service annotation.
 */
@Entity
@Table(name = "monitored_services")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MonitoredService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private String url;

    private String description;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ServiceStatus status = ServiceStatus.UNKNOWN;

    @Builder.Default
    private Integer consecutiveFailures = 0;

    @Builder.Default
    private Long lastResponseTimeMs = 0L;

    private LocalDateTime lastCheckedAt;

    @Builder.Default
    private Boolean enabled = true;

    @CreatedDate
    private LocalDateTime createdAt;

    public enum ServiceStatus { HEALTHY, DEGRADED, DOWN, UNKNOWN }
}
