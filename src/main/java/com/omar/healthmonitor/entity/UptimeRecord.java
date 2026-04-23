package com.omar.healthmonitor.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/**
 * Daily uptime percentage record per service.
 */
@Entity
@Table(name = "uptime_records")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UptimeRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false)
    private MonitoredService service;

    private LocalDate date;
    private Integer totalChecks;
    private Integer successfulChecks;
    private Double uptimePercent;
}
