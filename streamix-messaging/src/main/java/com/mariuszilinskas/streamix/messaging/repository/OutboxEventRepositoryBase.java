package com.mariuszilinskas.streamix.messaging.repository;

import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@NoRepositoryBean
public interface OutboxEventRepositoryBase<T extends AbstractOutboxEvent> extends JpaRepository<T, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("""
            SELECT e FROM #{#entityName} e
            WHERE e.publishedAt IS NULL
              AND e.failedAt IS NULL
              AND (e.claimedBy IS NULL OR e.claimedAt < :leaseExpiry)
              AND (e.nextAttemptAt IS NULL OR e.nextAttemptAt <= :now)
            ORDER BY e.createdAt ASC
            """)
    List<T> findEligibleForClaim(
            @Param("now") Instant now,
            @Param("leaseExpiry") Instant leaseExpiry,
            Pageable pageable
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE #{#entityName} e
            SET e.claimedBy = :claimedBy,
                e.claimedAt = :claimedAt,
                e.claimToken = :claimToken,
                e.attempts = e.attempts + 1
            WHERE e.id IN :ids
              AND e.publishedAt IS NULL
              AND e.failedAt IS NULL
              AND (e.claimedBy IS NULL OR e.claimedAt < :leaseExpiry)
              AND (e.nextAttemptAt IS NULL OR e.nextAttemptAt <= :claimedAt)
            """)
    int claimEvents(
            @Param("ids") List<UUID> ids,
            @Param("claimedBy") String claimedBy,
            @Param("claimedAt") Instant claimedAt,
            @Param("leaseExpiry") Instant leaseExpiry,
            @Param("claimToken") UUID claimToken
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE #{#entityName} e
            SET e.publishedAt = :publishedAt,
                e.claimedBy = NULL,
                e.claimedAt = NULL,
                e.claimToken = NULL
            WHERE e.id = :id
              AND e.claimToken = :claimToken
            """)
    int markPublished(
            @Param("id") UUID id,
            @Param("publishedAt") Instant publishedAt,
            @Param("claimToken") UUID claimToken
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE #{#entityName} e
            SET e.attempts = :attempts,
                e.nextAttemptAt = :nextAttemptAt,
                e.lastError = :lastError,
                e.claimedBy = NULL,
                e.claimedAt = NULL,
                e.claimToken = NULL
            WHERE e.id = :id
              AND e.claimToken = :claimToken
            """)
    int scheduleRetry(
            @Param("id") UUID id,
            @Param("attempts") int attempts,
            @Param("nextAttemptAt") Instant nextAttemptAt,
            @Param("lastError") String lastError,
            @Param("claimToken") UUID claimToken
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE #{#entityName} e
            SET e.failedAt = :failedAt,
                e.lastError = :lastError,
                e.attempts = :attempts,
                e.claimedBy = NULL,
                e.claimedAt = NULL,
                e.claimToken = NULL
            WHERE e.id = :id
              AND e.claimToken = :claimToken
            """)
    int markFailed(
            @Param("id") UUID id,
            @Param("failedAt") Instant failedAt,
            @Param("lastError") String lastError,
            @Param("attempts") int attempts,
            @Param("claimToken") UUID claimToken
    );

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE #{#entityName} e
            SET e.failedAt = NULL,
                e.lastError = NULL,
                e.attempts = 0,
                e.nextAttemptAt = NULL,
                e.claimedBy = NULL,
                e.claimedAt = NULL,
                e.claimToken = NULL
            WHERE e.id = :id
              AND e.failedAt IS NOT NULL
            """)
    int resetForRetry(@Param("id") UUID id);

    @Query("""
            SELECT e FROM #{#entityName} e
            WHERE e.failedAt IS NOT NULL
            ORDER BY e.failedAt DESC
            """)
    List<T> findFailed(Pageable pageable);

}