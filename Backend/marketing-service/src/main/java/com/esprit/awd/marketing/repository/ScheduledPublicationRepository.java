package com.esprit.awd.marketing.repository;

import com.esprit.awd.marketing.entity.PublicationStatus;
import com.esprit.awd.marketing.entity.ScheduledPublication;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ScheduledPublicationRepository extends JpaRepository<ScheduledPublication, Long>, JpaSpecificationExecutor<ScheduledPublication> {

    @EntityGraph(attributePaths = {"campaign", "content", "socialAccount"})
    List<ScheduledPublication> findByCampaignIdOrderByScheduledDateAsc(Long campaignId);

    @EntityGraph(attributePaths = {"campaign", "content", "socialAccount"})
    List<ScheduledPublication> findByCampaignOwnerEmailIgnoreCaseOrderByScheduledDateAsc(String ownerEmail);

    @EntityGraph(attributePaths = {"campaign", "content", "socialAccount"})
    List<ScheduledPublication> findAllByOrderByScheduledDateAsc();

    @EntityGraph(attributePaths = {"campaign", "content", "socialAccount"})
    List<ScheduledPublication> findByStatusAndScheduledDateLessThanEqual(PublicationStatus status, LocalDateTime now);

    @Query("""
            SELECT p.id
            FROM ScheduledPublication p
            WHERE p.status = :status
              AND p.scheduledDate <= :now
            ORDER BY p.scheduledDate ASC, p.id ASC
            """)
    List<Long> findDueIdsForPublishing(@Param("status") PublicationStatus status,
                                       @Param("now") LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE ScheduledPublication p
            SET p.status = :publishingStatus,
                p.lastAttemptAt = :now,
                p.updatedAt = :now,
                p.version = p.version + 1
            WHERE p.id = :id
              AND p.status IN :claimableStatuses
            """)
    int claimForPublishing(@Param("id") Long id,
                           @Param("publishingStatus") PublicationStatus publishingStatus,
                           @Param("claimableStatuses") Collection<PublicationStatus> claimableStatuses,
                           @Param("now") LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE ScheduledPublication p
            SET p.status = :failedStatus,
                p.failureReason = :reason,
                p.updatedAt = :now,
                p.version = p.version + 1
            WHERE p.status = :publishingStatus
              AND p.lastAttemptAt < :staleBefore
            """)
    int recoverStalePublishing(@Param("publishingStatus") PublicationStatus publishingStatus,
                               @Param("failedStatus") PublicationStatus failedStatus,
                               @Param("staleBefore") LocalDateTime staleBefore,
                               @Param("reason") String reason,
                               @Param("now") LocalDateTime now);

    @EntityGraph(attributePaths = {"campaign", "content", "socialAccount"})
    Optional<ScheduledPublication> findWithDetailsById(Long id);

    long countBySocialAccountId(Long socialAccountId);

    long countByCampaignId(Long campaignId);

    long countByContentId(Long contentId);
}
