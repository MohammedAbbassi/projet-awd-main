package com.esprit.awd.marketing.repository;

import com.esprit.awd.marketing.entity.PublicationStatus;
import com.esprit.awd.marketing.entity.ScheduledPublication;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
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

    @EntityGraph(attributePaths = {"campaign", "content", "socialAccount"})
    Optional<ScheduledPublication> findWithDetailsById(Long id);

    long countBySocialAccountId(Long socialAccountId);

    long countByCampaignId(Long campaignId);

    long countByContentId(Long contentId);
}
