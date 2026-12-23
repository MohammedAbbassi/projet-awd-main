package com.esprit.awd.marketing.repository;

import com.esprit.awd.marketing.entity.MarketingContent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface MarketingContentRepository extends JpaRepository<MarketingContent, Long>, JpaSpecificationExecutor<MarketingContent> {

    List<MarketingContent> findByCampaignIdOrderByCreatedAtDesc(Long campaignId);

    Page<MarketingContent> findByCampaignId(Long campaignId, Pageable pageable);

    Page<MarketingContent> findByCampaignOwnerEmailIgnoreCase(String ownerEmail, Pageable pageable);
}
