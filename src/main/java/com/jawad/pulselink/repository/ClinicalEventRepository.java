package com.jawad.pulselink.repository;

import com.jawad.pulselink.domain.event.ClinicalEvent;
import com.jawad.pulselink.domain.event.EventStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface ClinicalEventRepository extends JpaRepository<ClinicalEvent, UUID> {

    Page<ClinicalEvent> findByPatientIdOrderByIngestedAtDesc(String patientId, Pageable pageable);

    List<ClinicalEvent> findByTargetPhysicianIdAndEventStatusIn(
            String physicianId, List<EventStatus> statuses);

    @Query("""
        SELECT e FROM ClinicalEvent e
        WHERE e.eventStatus = :status AND e.ingestedAt < :threshold
        ORDER BY e.ingestedAt ASC
        LIMIT :limit
        """)
    List<ClinicalEvent> findStalledEvents(
            @Param("status") EventStatus status,
            @Param("threshold") Instant threshold,
            @Param("limit") int limit);

    @Query("SELECT COUNT(e) FROM ClinicalEvent e WHERE e.ingestedAt >= :since")
    long countIngestedSince(@Param("since") Instant since);

    @Query("""
        SELECT AVG(e.routingLatencyNanos) FROM ClinicalEvent e
        WHERE e.eventStatus = :status AND e.physicianAlertedAt >= :since
        AND e.routingLatencyNanos IS NOT NULL
        """)
    Double avgRoutingLatencyNanosFor(
            @Param("status") EventStatus status,
            @Param("since") Instant since);

    @Query("SELECT COUNT(e) FROM ClinicalEvent e WHERE e.eventStatus = :status")
    long countByStatus(@Param("status") EventStatus status);

    @Modifying
    @Query("DELETE FROM ClinicalEvent e WHERE e.eventStatus = :status AND e.ingestedAt < :before")
    int purgeDeadLetterBefore(@Param("status") EventStatus status, @Param("before") Instant before);
}
