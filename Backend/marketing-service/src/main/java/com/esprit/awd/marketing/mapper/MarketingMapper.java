package com.esprit.awd.marketing.mapper;

import com.esprit.awd.marketing.dto.*;
import com.esprit.awd.marketing.entity.*;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.function.Function;

@Component
public class MarketingMapper {

    public <E, D> PageResponse<D> toPageResponse(Page<E> page, Function<E, D> elementMapper) {
        return PageResponse.from(page.map(elementMapper));
    }

    public CampaignResponse toCampaignResponse(MarketingCampaign campaign) {
        CampaignResponse dto = new CampaignResponse();
        dto.setId(campaign.getId());
        dto.setStoreId(campaign.getStoreId());
        dto.setOwnerEmail(campaign.getOwnerEmail());
        dto.setName(campaign.getName());
        dto.setChannel(campaign.getChannel());
        dto.setObjective(campaign.getObjective());
        dto.setBudget(campaign.getBudget());
        dto.setStartDate(campaign.getStartDate());
        dto.setEndDate(campaign.getEndDate());
        dto.setStatus(campaign.getStatus());
        dto.setContentsCount(campaign.getContents() != null ? campaign.getContents().size() : 0);
        dto.setPublicationsCount(campaign.getScheduledPublications() != null ? campaign.getScheduledPublications().size() : 0);
        dto.setCreatedAt(campaign.getCreatedAt());
        dto.setUpdatedAt(campaign.getUpdatedAt());
        return dto;
    }

    public ContentResponse toContentResponse(MarketingContent content) {
        ContentResponse dto = new ContentResponse();
        dto.setId(content.getId());
        dto.setCampaignId(content.getCampaign().getId());
        dto.setCampaignName(content.getCampaign().getName());
        dto.setTitle(content.getTitle());
        dto.setDescription(content.getDescription());
        dto.setMediaUrl(content.getMediaUrl());
        dto.setContentType(content.getContentType());
        dto.setCreatedAt(content.getCreatedAt());
        dto.setUpdatedAt(content.getUpdatedAt());
        return dto;
    }

    public SocialAccountResponse toSocialAccountResponse(SocialAccount account) {
        SocialAccountResponse dto = new SocialAccountResponse();
        dto.setId(account.getId());
        dto.setStoreId(account.getStoreId());
        dto.setOwnerEmail(account.getOwnerEmail());
        dto.setPlatform(account.getPlatform());
        dto.setAccountName(account.getAccountName());
        dto.setAccountHandle(account.getAccountHandle());
        dto.setConnected(account.getConnected());
        dto.setConnectedAt(account.getConnectedAt());
        dto.setDisconnectedAt(account.getDisconnectedAt());
        return dto;
    }

    public PublicationResponse toPublicationResponse(ScheduledPublication publication) {
        return toPublicationResponse(publication, findLatestMetric(publication));
    }

    public PublicationResponse toPublicationResponse(ScheduledPublication publication, PerformanceMetric latestMetric) {
        PublicationResponse dto = new PublicationResponse();
        dto.setId(publication.getId());
        dto.setCampaignId(publication.getCampaign().getId());
        dto.setStoreId(publication.getCampaign().getStoreId());
        dto.setCampaignName(publication.getCampaign().getName());
        dto.setContentId(publication.getContent().getId());
        dto.setContentTitle(publication.getContent().getTitle());
        dto.setContentDescription(publication.getContent().getDescription());
        dto.setMediaUrl(publication.getContent().getMediaUrl());
        dto.setContentType(publication.getContent().getContentType());
        dto.setSocialAccountId(publication.getSocialAccount().getId());
        dto.setPlatform(publication.getSocialAccount().getPlatform());
        dto.setAccountName(publication.getSocialAccount().getAccountName());
        dto.setScheduledDate(publication.getScheduledDate());
        dto.setPublishedAt(publication.getPublishedAt());
        dto.setStatus(publication.getStatus());
        dto.setCaption(publication.getCaption());
        dto.setLastAttemptAt(publication.getLastAttemptAt());
        dto.setAttemptCount(publication.getAttemptCount());
        dto.setFailureReason(publication.getFailureReason());
        dto.setExternalPostId(publication.getExternalPostId());
        dto.setLatestMetrics(latestMetric != null ? toMetricResponse(latestMetric) : null);
        dto.setCreatedAt(publication.getCreatedAt());
        dto.setUpdatedAt(publication.getUpdatedAt());
        return dto;
    }

    public PerformanceMetricResponse toMetricResponse(PerformanceMetric metric) {
        PerformanceMetricResponse dto = new PerformanceMetricResponse();
        dto.setId(metric.getId());
        dto.setPublicationId(metric.getPublication().getId());
        dto.setPlatform(metric.getPublication().getSocialAccount().getPlatform());
        dto.setReach(metric.getReach());
        dto.setLikes(metric.getLikes());
        dto.setComments(metric.getComments());
        dto.setShares(metric.getShares());
        dto.setEngagementRate(metric.getEngagementRate());
        dto.setDataSource(metric.getDataSource());
        dto.setRecordedAt(metric.getRecordedAt());
        dto.setUpdatedAt(metric.getUpdatedAt());
        return dto;
    }

    public PerformanceMetric findLatestMetric(ScheduledPublication publication) {
        if (publication.getPerformanceMetrics() == null || publication.getPerformanceMetrics().isEmpty()) {
            return null;
        }
        return publication.getPerformanceMetrics().stream()
                .max(Comparator.comparing(PerformanceMetric::getRecordedAt)
                        .thenComparing(PerformanceMetric::getId))
                .orElse(null);
    }
}
