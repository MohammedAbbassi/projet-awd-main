package com.esprit.awd.marketing.dto;

import com.esprit.awd.marketing.entity.CampaignStatus;

import java.util.List;

public class CampaignPerformanceResponse {

    private Long campaignId;
    private String campaignName;
    private CampaignStatus status;
    private long totalPublications;
    private long publishedCount;
    private long scheduledCount;
    private long failedCount;
    private long cancelledCount;
    private long totalReach;
    private long totalLikes;
    private long totalComments;
    private long totalShares;
    private double overallEngagementRate;
    private List<PlatformPerformanceSummary> platformBreakdown;

    public CampaignPerformanceResponse() {}

    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public String getCampaignName() { return campaignName; }
    public void setCampaignName(String campaignName) { this.campaignName = campaignName; }
    public CampaignStatus getStatus() { return status; }
    public void setStatus(CampaignStatus status) { this.status = status; }
    public long getTotalPublications() { return totalPublications; }
    public void setTotalPublications(long totalPublications) { this.totalPublications = totalPublications; }
    public long getPublishedCount() { return publishedCount; }
    public void setPublishedCount(long publishedCount) { this.publishedCount = publishedCount; }
    public long getScheduledCount() { return scheduledCount; }
    public void setScheduledCount(long scheduledCount) { this.scheduledCount = scheduledCount; }
    public long getFailedCount() { return failedCount; }
    public void setFailedCount(long failedCount) { this.failedCount = failedCount; }
    public long getCancelledCount() { return cancelledCount; }
    public void setCancelledCount(long cancelledCount) { this.cancelledCount = cancelledCount; }
    public long getTotalReach() { return totalReach; }
    public void setTotalReach(long totalReach) { this.totalReach = totalReach; }
    public long getTotalLikes() { return totalLikes; }
    public void setTotalLikes(long totalLikes) { this.totalLikes = totalLikes; }
    public long getTotalComments() { return totalComments; }
    public void setTotalComments(long totalComments) { this.totalComments = totalComments; }
    public long getTotalShares() { return totalShares; }
    public void setTotalShares(long totalShares) { this.totalShares = totalShares; }
    public double getOverallEngagementRate() { return overallEngagementRate; }
    public void setOverallEngagementRate(double overallEngagementRate) { this.overallEngagementRate = overallEngagementRate; }
    public List<PlatformPerformanceSummary> getPlatformBreakdown() { return platformBreakdown; }
    public void setPlatformBreakdown(List<PlatformPerformanceSummary> platformBreakdown) { this.platformBreakdown = platformBreakdown; }
}
