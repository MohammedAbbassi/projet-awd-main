package com.esprit.awd.marketing.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entite UML ScheduledPublication : publication planifiee liant campagne, contenu et compte social.
 */
@Entity
@Table(name = "scheduled_posts")
public class ScheduledPublication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime scheduledDate;

    private LocalDateTime publishedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PublicationStatus status = PublicationStatus.SCHEDULED;

    @Column(length = 2000)
    private String caption;

    private LocalDateTime lastAttemptAt;

    @Column(nullable = false)
    private Integer attemptCount = 0;

    @Column(length = 500)
    private String failureReason;

    private String externalPostId;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private MarketingCampaign campaign;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "content_id", nullable = false)
    private MarketingContent content;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "social_account_id", nullable = false)
    private SocialAccount socialAccount;

    @JsonIgnore
    @OneToMany(mappedBy = "publication", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PerformanceMetric> performanceMetrics = new ArrayList<>();

    public ScheduledPublication() {}

    public void schedulePublication(LocalDateTime date) {
        this.scheduledDate = date;
        this.status = PublicationStatus.SCHEDULED;
        this.failureReason = null;
    }

    public void publishContent() {
        this.status = PublicationStatus.PUBLISHED;
        this.publishedAt = LocalDateTime.now();
        this.lastAttemptAt = this.publishedAt;
        this.attemptCount = (this.attemptCount != null ? this.attemptCount : 0) + 1;
        this.failureReason = null;
    }

    public void markFailed(String reason) {
        this.status = PublicationStatus.FAILED;
        this.lastAttemptAt = LocalDateTime.now();
        this.attemptCount = (this.attemptCount != null ? this.attemptCount : 0) + 1;
        this.failureReason = reason != null && reason.length() > 500 ? reason.substring(0, 500) : reason;
    }

    public void cancelPublication() {
        this.status = PublicationStatus.CANCELLED;
    }

    public void markPublishing() {
        this.status = PublicationStatus.PUBLISHING;
        this.lastAttemptAt = LocalDateTime.now();
        this.failureReason = null;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) {
            this.status = PublicationStatus.SCHEDULED;
        }
        if (this.attemptCount == null) {
            this.attemptCount = 0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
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
    public Long getVersion() { return version; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public MarketingCampaign getCampaign() { return campaign; }
    public void setCampaign(MarketingCampaign campaign) { this.campaign = campaign; }
    public MarketingContent getContent() { return content; }
    public void setContent(MarketingContent content) { this.content = content; }
    public SocialAccount getSocialAccount() { return socialAccount; }
    public void setSocialAccount(SocialAccount socialAccount) { this.socialAccount = socialAccount; }
    public List<PerformanceMetric> getPerformanceMetrics() { return performanceMetrics; }
}
