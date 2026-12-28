package com.esprit.awd.marketing.dto;

import com.esprit.awd.marketing.entity.ContentType;
import com.esprit.awd.marketing.entity.PublicationStatus;
import com.esprit.awd.marketing.entity.SocialPlatform;

import java.time.LocalDateTime;

public class PublicationResponse {

    private Long id;
    private Long postId;
    private Long campaignId;
    private Long storeId;
    private String campaignName;
    private Long contentId;
    private String contentTitle;
    private String contentDescription;
    private String mediaUrl;
    private ContentType contentType;
    private Long socialAccountId;
    private SocialPlatform platform;
    private String accountName;
    private LocalDateTime scheduledDate;
    private LocalDateTime publishedAt;
    private PublicationStatus status;
    private String caption;
    private LocalDateTime lastAttemptAt;
    private Integer attemptCount;
    private String failureReason;
    private String externalPostId;
    private PerformanceMetricResponse latestMetrics;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public PublicationResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; this.postId = id; }
    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public Long getStoreId() { return storeId; }
    public void setStoreId(Long storeId) { this.storeId = storeId; }
    public String getCampaignName() { return campaignName; }
    public void setCampaignName(String campaignName) { this.campaignName = campaignName; }
    public Long getContentId() { return contentId; }
    public void setContentId(Long contentId) { this.contentId = contentId; }
    public String getContentTitle() { return contentTitle; }
    public void setContentTitle(String contentTitle) { this.contentTitle = contentTitle; }
    public String getContentDescription() { return contentDescription; }
    public void setContentDescription(String contentDescription) { this.contentDescription = contentDescription; }
    public String getMediaUrl() { return mediaUrl; }
    public void setMediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; }
    public ContentType getContentType() { return contentType; }
    public void setContentType(ContentType contentType) { this.contentType = contentType; }
    public Long getSocialAccountId() { return socialAccountId; }
    public void setSocialAccountId(Long socialAccountId) { this.socialAccountId = socialAccountId; }
    public SocialPlatform getPlatform() { return platform; }
    public void setPlatform(SocialPlatform platform) { this.platform = platform; }
    public String getAccountName() { return accountName; }
    public void setAccountName(String accountName) { this.accountName = accountName; }
    public LocalDateTime getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDateTime scheduledDate) { this.scheduledDate = scheduledDate; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public PublicationStatus getStatus() { return status; }
    public void setStatus(PublicationStatus status) { this.status = status; }
    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }
    public LocalDateTime getLastAttemptAt() { return lastAttemptAt; }
    public void setLastAttemptAt(LocalDateTime lastAttemptAt) { this.lastAttemptAt = lastAttemptAt; }
    public Integer getAttemptCount() { return attemptCount; }
    public void setAttemptCount(Integer attemptCount) { this.attemptCount = attemptCount; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public String getExternalPostId() { return externalPostId; }
    public void setExternalPostId(String externalPostId) { this.externalPostId = externalPostId; }
    public PerformanceMetricResponse getLatestMetrics() { return latestMetrics; }
    public void setLatestMetrics(PerformanceMetricResponse latestMetrics) { this.latestMetrics = latestMetrics; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
