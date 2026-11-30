package com.esprit.awd.marketing.dto;

import com.esprit.awd.marketing.entity.CampaignStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class CampaignResponse {

    private Long id;
    private Long campaignId;
    private Long storeId;
    private String ownerEmail;
    private String name;
    private String channel;
    private String objective;
    private BigDecimal budget;
    private LocalDate startDate;
    private LocalDate endDate;
    private CampaignStatus status;
    private int contentsCount;
    private int publicationsCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public CampaignResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; this.campaignId = id; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public Long getStoreId() { return storeId; }
    public void setStoreId(Long storeId) { this.storeId = storeId; }
    public String getOwnerEmail() { return ownerEmail; }
    public void setOwnerEmail(String ownerEmail) { this.ownerEmail = ownerEmail; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getObjective() { return objective; }
    public void setObjective(String objective) { this.objective = objective; }
    public BigDecimal getBudget() { return budget; }
    public void setBudget(BigDecimal budget) { this.budget = budget; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public CampaignStatus getStatus() { return status; }
    public void setStatus(CampaignStatus status) { this.status = status; }
    public int getContentsCount() { return contentsCount; }
    public void setContentsCount(int contentsCount) { this.contentsCount = contentsCount; }
    public int getPublicationsCount() { return publicationsCount; }
    public void setPublicationsCount(int publicationsCount) { this.publicationsCount = publicationsCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
