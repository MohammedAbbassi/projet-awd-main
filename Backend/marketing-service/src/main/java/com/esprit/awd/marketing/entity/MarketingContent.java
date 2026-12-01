package com.esprit.awd.marketing.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entite UML MarketingContent : support marketing (titre, description, mediaUrl, type) associe a une campagne.
 */
@Entity
@Table(name = "marketing_contents")
public class MarketingContent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(length = 1000)
    private String mediaUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContentType contentType = ContentType.POST;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private MarketingCampaign campaign;

    @JsonIgnore
    @OneToMany(mappedBy = "content")
    private List<ScheduledPublication> publications = new ArrayList<>();

    public MarketingContent() {}

    public void createContent(MarketingCampaign campaign,
                              String title,
                              String description,
                              String mediaUrl,
                              ContentType contentType) {
        this.campaign = campaign;
        editContent(title, description, mediaUrl, contentType);
        if (this.contentType == null) {
            this.contentType = ContentType.POST;
        }
    }

    public void editContent(String title,
                            String description,
                            String mediaUrl,
                            ContentType contentType) {
        if (title != null && !title.isBlank()) {
            this.title = title.trim();
        }
        this.description = description;
        this.mediaUrl = mediaUrl;
        if (contentType != null) {
            this.contentType = contentType;
        }
    }

    public void deleteContent() {
        this.campaign = null;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.contentType == null) {
            this.contentType = ContentType.POST;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getMediaUrl() { return mediaUrl; }
    public void setMediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; }
    public ContentType getContentType() { return contentType; }
    public void setContentType(ContentType contentType) { this.contentType = contentType; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public MarketingCampaign getCampaign() { return campaign; }
    public void setCampaign(MarketingCampaign campaign) { this.campaign = campaign; }
    public List<ScheduledPublication> getPublications() { return publications; }
}
