package com.esprit.awd.marketing.dto;

import java.util.List;

public class MarketingPerformanceOverviewResponse {

    private long totalCampaigns;
    private long activeCampaigns;
    private long connectedSocialAccounts;
    private long totalPublications;
    private long publishedPublications;
    private long scheduledPublications;
    private long totalReach;
    private long totalLikes;
    private long totalComments;
    private long totalShares;
    private double overallEngagementRate;
    private List<PlatformPerformanceSummary> platformBreakdown;
    private List<PublicationResponse> topPublications;

    public MarketingPerformanceOverviewResponse() {}

    public long getTotalCampaigns() { return totalCampaigns; }
    public void setTotalCampaigns(long totalCampaigns) { this.totalCampaigns = totalCampaigns; }
    public long getActiveCampaigns() { return activeCampaigns; }
    public void setActiveCampaigns(long activeCampaigns) { this.activeCampaigns = activeCampaigns; }
    public long getConnectedSocialAccounts() { return connectedSocialAccounts; }
    public void setConnectedSocialAccounts(long connectedSocialAccounts) { this.connectedSocialAccounts = connectedSocialAccounts; }
    public long getTotalPublications() { return totalPublications; }
    public void setTotalPublications(long totalPublications) { this.totalPublications = totalPublications; }
    public long getPublishedPublications() { return publishedPublications; }
    public void setPublishedPublications(long publishedPublications) { this.publishedPublications = publishedPublications; }
    public long getScheduledPublications() { return scheduledPublications; }
    public void setScheduledPublications(long scheduledPublications) { this.scheduledPublications = scheduledPublications; }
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
    public List<PublicationResponse> getTopPublications() { return topPublications; }
    public void setTopPublications(List<PublicationResponse> topPublications) { this.topPublications = topPublications; }
}
