package com.esprit.awd.marketing.repository;

import com.esprit.awd.marketing.entity.PerformanceMetric;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PerformanceMetricRepository extends JpaRepository<PerformanceMetric, Long> {

    List<PerformanceMetric> findByPublicationIdOrderByRecordedAtDesc(Long publicationId);

    @EntityGraph(attributePaths = {"publication", "publication.campaign", "publication.content", "publication.socialAccount"})
    List<PerformanceMetric> findByPublicationCampaignId(Long campaignId);

    @EntityGraph(attributePaths = {"publication", "publication.campaign", "publication.content", "publication.socialAccount"})
    List<PerformanceMetric> findByPublicationCampaignOwnerEmailIgnoreCase(String ownerEmail);
}
