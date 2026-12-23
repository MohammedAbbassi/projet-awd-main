package com.esprit.awd.marketing.dto;

import com.esprit.awd.marketing.entity.ContentType;
import com.esprit.awd.marketing.entity.SocialPlatform;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Requete de planification d'une publication.
 * Supporte a la fois le contrat simplifie Slide 24 ({content, platform, publishAt})
 * et le modele UML complet ({campaignId, contentId, socialAccountId, scheduledDate}).
 */
public class SchedulePublicationRequest {

    @Positive(message = "campaignId doit etre strictement positif")
    private Long campaignId;

    // Mode UML (references existantes)
    @Positive(message = "contentId doit etre strictement positif")
    private Long contentId;
    @Positive(message = "socialAccountId doit etre strictement positif")
    private Long socialAccountId;
    private LocalDateTime scheduledDate;

    // Mode simplifie Slide 24 ({content, platform, publishAt})
    private String content;
    private String title;

    @Size(max = 1000, message = "L'URL media ne doit pas depasser 1000 caracteres")
    @Pattern(regexp = "^$|https?://\\S+", message = "mediaUrl doit etre une URL HTTP/HTTPS valide")
    private String mediaUrl;
    private ContentType contentType;
    private SocialPlatform platform;
    private String accountName;
    private LocalDateTime publishAt;

    private String caption;

    public SchedulePublicationRequest() {}

    public LocalDateTime resolveScheduledDate() {
        return scheduledDate != null ? scheduledDate : publishAt;
    }

    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public Long getContentId() { return contentId; }
    public void setContentId(Long contentId) { this.contentId = contentId; }
    public Long getSocialAccountId() { return socialAccountId; }
    public void setSocialAccountId(Long socialAccountId) { this.socialAccountId = socialAccountId; }
    public LocalDateTime getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDateTime scheduledDate) { this.scheduledDate = scheduledDate; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMediaUrl() { return mediaUrl; }
    public void setMediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; }
    public ContentType getContentType() { return contentType; }
    public void setContentType(ContentType contentType) { this.contentType = contentType; }
    public SocialPlatform getPlatform() { return platform; }
    public void setPlatform(SocialPlatform platform) { this.platform = platform; }
    public String getAccountName() { return accountName; }
    public void setAccountName(String accountName) { this.accountName = accountName; }
    public LocalDateTime getPublishAt() { return publishAt; }
    public void setPublishAt(LocalDateTime publishAt) { this.publishAt = publishAt; }
    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }
}
