package com.esprit.awd.marketing.dto;

import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

public class UpdatePublicationRequest {

    private LocalDateTime scheduledDate;
    private LocalDateTime publishAt;
    @Positive(message = "socialAccountId doit etre strictement positif")
    private Long socialAccountId;
    @Positive(message = "contentId doit etre strictement positif")
    private Long contentId;
    private String caption;

    public UpdatePublicationRequest() {}

    public LocalDateTime resolveScheduledDate() {
        return scheduledDate != null ? scheduledDate : publishAt;
    }

    public LocalDateTime getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDateTime scheduledDate) { this.scheduledDate = scheduledDate; }
    public LocalDateTime getPublishAt() { return publishAt; }
    public void setPublishAt(LocalDateTime publishAt) { this.publishAt = publishAt; }
    public Long getSocialAccountId() { return socialAccountId; }
    public void setSocialAccountId(Long socialAccountId) { this.socialAccountId = socialAccountId; }
    public Long getContentId() { return contentId; }
    public void setContentId(Long contentId) { this.contentId = contentId; }
    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }
}
