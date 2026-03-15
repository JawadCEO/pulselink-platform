package com.jawad.pulselink.repository;

import com.jawad.pulselink.domain.audit.AuditTrail;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public interface AuditTrailRepository extends JpaRepository<AuditTrail, UUID> {
    Page<AuditTrail> findByClinicalEventIdOrderByOccurredAtDesc(UUID clinicalEventId, Pageable pageable);
}
