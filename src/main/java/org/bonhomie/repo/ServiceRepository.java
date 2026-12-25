package org.bonhomie.repo;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bonhomie.domain.ServiceRecord;
import org.bonhomie.domain.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence for HSDS services.
 *
 * <p>{@code findDueForReverification} backs the re-verification queue: anything
 * never checked, or checked too long ago, ordered oldest first. Continuous
 * re-verification is what keeps the index trustworthy, so this query is the
 * entry point for both the AI re-check agents and human verification sprints.
 */
public interface ServiceRepository extends JpaRepository<ServiceRecord, UUID> {

    List<ServiceRecord> findByJurisdictionStartingWith(String jurisdictionPrefix);

    long countByVerificationStatus(VerificationStatus status);

    @Query("""
           select s from ServiceRecord s
           where s.verificationStatus <> org.bonhomie.domain.VerificationStatus.REPORTED_CLOSED
             and (s.lastVerifiedAt is null or s.lastVerifiedAt < :cutoff)
           order by s.lastVerifiedAt asc nulls first
           """)
    List<ServiceRecord> findDueForReverification(@Param("cutoff") Instant cutoff);

    Optional<ServiceRecord> findBySourceSystemAndExternalId(String sourceSystem, String externalId);
}
