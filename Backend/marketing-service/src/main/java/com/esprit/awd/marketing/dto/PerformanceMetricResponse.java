package com.esprit.awd.marketing.dto;

import com.esprit.awd.marketing.entity.SocialPlatform;

import java.time.LocalDateTime;

public class PerformanceMetricResponse {

    private Long id;
    private Long publicationId;
    private SocialPlatform platform;
    private Integer reach;
    private Integer likes;
    private Integer comments;
    private Integer shares;
    private Double engagementRate;
    private String dataSource;
    private LocalDateTime recordedAt;
    private LocalDateTime updatedAt;

    public PerformanceMetricResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPublicationId() { return publicationId; }
    public void setPublicationId(Long publicationId) { this.publicationId = publicationId; }
    public SocialPlatform getPlatform() { return platform; }
    public void setPlatform(SocialPlatform platform) { this.platform = platform; }
    public Integer getReach() { return reach; }
    public void setReach(Integer reach) { this.reach = reach; }
    public Integer getLikes() { return likes; }
    public void setLikes(Integer likes) { this.likes = likes; }
    public Integer getComments() { return comments; }
    public void setComments(Integer comments) { this.comments = comments; }
    public Integer getShares() { return shares; }
    public void setShares(Integer shares) { this.shares = shares; }
    public Double getEngagementRate() { return engagementRate; }
    public void setEngagementRate(Double engagementRate) { this.engagementRate = engagementRate; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
