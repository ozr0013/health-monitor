package com.omar.healthmonitor.repository;

import com.omar.healthmonitor.entity.UptimeRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface UptimeRecordRepository extends JpaRepository<UptimeRecord, Long> {
    Optional<UptimeRecord> findByServiceIdAndDate(Long serviceId, LocalDate date);

    @Query("SELECT AVG(u.uptimePercent) FROM UptimeRecord u WHERE u.service.id = :serviceId " +
           "AND u.date >= :since")
    Double avgUptimeSince(@Param("serviceId") Long serviceId, @Param("since") LocalDate since);
}
