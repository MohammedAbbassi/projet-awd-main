package com.esprit.awd.marketing.dto;

import com.esprit.awd.marketing.entity.SocialPlatform;

public class PlatformPerformanceSummary {

    private SocialPlatform platform;
    private long publicationsCount;
    private long publishedCount;
    private long totalReach;
    private long totalLikes;
    private long totalComments;
    private long totalShares;
    private double engagementRate;

    public PlatformPerformanceSummary() {}

    public PlatformPerformanceSummary(SocialPlatform platform, long publicationsCount, long publishedCount,
                                      long totalReach, long totalLikes, long totalComments, long totalShares,
                                      double engagementRate) {
        this.platform = platform;
        this.publicationsCount = publicationsCount;
        this.publishedCount = publishedCount;
        this.totalReach = totalReach;
        this.totalLikes = totalLikes;
        this.totalComments = totalComments;
        this.totalShares = totalShares;
        this.engagementRate = engagementRate;
    }

    public SocialPlatform getPlatform() { return platform; }
    public long getPublicationsCount() { return publicationsCount; }
    public long getPublishedCount() { return publishedCount; }
    public long getTotalReach() { return totalReach; }
    public long getTotalLikes() { return totalLikes; }
    public long getTotalComments() { return totalComments; }
    public long getTotalShares() { return totalShares; }
    public double getEngagementRate() { return engagementRate; }
}
