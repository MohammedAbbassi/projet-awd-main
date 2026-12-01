package com.esprit.awd.marketing.repository;

import com.esprit.awd.marketing.entity.MarketingCampaign;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface MarketingCampaignRepository extends JpaRepository<MarketingCampaign, Long>, JpaSpecificationExecutor<MarketingCampaign> {

    List<MarketingCampaign> findByOwnerEmailIgnoreCase(String ownerEmail);

    long countByOwnerEmailIgnoreCase(String ownerEmail);
}
