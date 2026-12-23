package com.esprit.awd.marketing.repository;

import com.esprit.awd.marketing.entity.OutboxEvent;
import com.esprit.awd.marketing.entity.OutboxStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus status);

    boolean existsByEventIdAndStatus(String eventId, OutboxStatus status);

    @Query("""
            SELECT e.id
            FROM OutboxEvent e
            WHERE e.status = :pendingStatus
              AND (e.nextAttemptAt IS NULL OR e.nextAttemptAt <= :now)
            ORDER BY e.createdAt ASC, e.id ASC
            """)
    List<Long> findClaimablePendingIds(@Param("pendingStatus") OutboxStatus pendingStatus,
                                       @Param("now") LocalDateTime now,
                                       Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE OutboxEvent e
            SET e.status = :processingStatus,
                e.lockedAt = :now,
                e.version = e.version + 1
            WHERE e.id = :id
              AND e.status = :pendingStatus
              AND (e.nextAttemptAt IS NULL OR e.nextAttemptAt <= :now)
            """)
    int claimForProcessing(@Param("id") Long id,
                           @Param("pendingStatus") OutboxStatus pendingStatus,
                           @Param("processingStatus") OutboxStatus processingStatus,
                           @Param("now") LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE OutboxEvent e
            SET e.status = :pendingStatus,
                e.lockedAt = NULL,
                e.nextAttemptAt = :now,
                e.lastError = :reason,
                e.version = e.version + 1
            WHERE e.status = :processingStatus
              AND e.lockedAt < :staleBefore
            """)
    int recoverStaleProcessing(@Param("processingStatus") OutboxStatus processingStatus,
                               @Param("pendingStatus") OutboxStatus pendingStatus,
                               @Param("staleBefore") LocalDateTime staleBefore,
                               @Param("now") LocalDateTime now,
                               @Param("reason") String reason);
}
