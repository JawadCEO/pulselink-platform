package com.jawad.pulselink.repository;

import com.jawad.pulselink.domain.event.ClinicalEventUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ClinicalEventUserRepository extends JpaRepository<ClinicalEventUser, UUID> {
    Optional<ClinicalEventUser> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
