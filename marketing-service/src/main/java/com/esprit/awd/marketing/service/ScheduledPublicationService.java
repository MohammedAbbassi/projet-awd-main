package com.esprit.awd.marketing.service;

import com.esprit.awd.marketing.dto.PageResponse;
import com.esprit.awd.marketing.dto.PublicationResponse;
import com.esprit.awd.marketing.dto.SchedulePublicationRequest;
import com.esprit.awd.marketing.dto.UpdatePublicationRequest;
import com.esprit.awd.marketing.entity.*;
import com.esprit.awd.marketing.exception.BadRequestException;
import com.esprit.awd.marketing.exception.BusinessConflictException;
import com.esprit.awd.marketing.exception.ResourceNotFoundException;
import com.esprit.awd.marketing.integration.SocialMediaIntegrationClient;
import com.esprit.awd.marketing.mapper.MarketingMapper;
import com.esprit.awd.marketing.repository.MarketingContentRepository;
import com.esprit.awd.marketing.repository.ScheduledPublicationRepository;
import com.esprit.awd.marketing.security.SecurityUtils;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ScheduledPublicationService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledPublicationService.class);

    private final ScheduledPublicationRepository publicationRepository;
    private final MarketingContentRepository contentRepository;
    private final CampaignService campaignService;
    private final MarketingContentService contentService;
    private final SocialAccountService socialAccountService;
    private final SecurityUtils securityUtils;
    private final MarketingMapper mapper;
    private final PublicationDispatchExecutor dispatchExecutor;
    private final SocialMediaIntegrationClient socialIntegrationClient;

    @Value("${marketing.scheduler.enabled:true}")
    private boolean schedulerEnabled;

    @Value("${marketing.scheduler.stale-publishing-seconds:300}")
    private long stalePublishingSeconds;

    public ScheduledPublicationService(ScheduledPublicationRepository publicationRepository,
                                       MarketingContentRepository contentRepository,
                                       CampaignService campaignService,
                                       MarketingContentService contentService,
                                       SocialAccountService socialAccountService,
                                       SecurityUtils securityUtils,
                                       MarketingMapper mapper,
                                       PublicationDispatchExecutor dispatchExecutor,
                                       SocialMediaIntegrationClient socialIntegrationClient) {
        this.publicationRepository = publicationRepository;
        this.contentRepository = contentRepository;
        this.campaignService = campaignService;
        this.contentService = contentService;
        this.socialAccountService = socialAccountService;
        this.securityUtils = securityUtils;
        this.mapper = mapper;
        this.dispatchExecutor = dispatchExecutor;
        this.socialIntegrationClient = socialIntegrationClient;
    }

    @Transactional
    public PublicationResponse scheduleUnderCampaign(Long campaignId, SchedulePublicationRequest request) {
        MarketingCampaign campaign = campaignService.getOwnedCampaignEntity(campaignId);
        if (campaign.getStatus() == CampaignStatus.CANCELLED || campaign.getStatus() == CampaignStatus.COMPLETED) {
            throw new BusinessConflictException("Impossible de planifier sur une campagne terminee ou annulee");
        }

        LocalDateTime scheduledDate = request.resolveScheduledDate();
        validateScheduledDate(scheduledDate, campaign);

        MarketingContentService.validateMediaUrl(request.getMediaUrl());
        MarketingContent content = resolveContent(campaign, request);
        SocialAccount socialAccount = resolveSocialAccount(campaign, request);

        ScheduledPublication publication = new ScheduledPublication();
        publication.setCampaign(campaign);
        publication.setContent(content);
        publication.setSocialAccount(socialAccount);
        publication.schedulePublication(scheduledDate);
        publication.setCaption(request.getCaption() != null ? request.getCaption() : content.getDescription());

        return mapper.toPublicationResponse(publicationRepository.save(publication));
    }

    @Transactional
    public PublicationResponse schedulePublication(SchedulePublicationRequest request) {
        if (request.getCampaignId() == null) {
            throw new BadRequestException("campaignId est obligatoire");
        }
        return scheduleUnderCampaign(request.getCampaignId(), request);
    }

    @Transactional(readOnly = true)
    public List<PublicationResponse> getCampaignPosts(Long campaignId) {
        campaignService.getOwnedCampaignEntity(campaignId);
        return publicationRepository.findByCampaignIdOrderByScheduledDateAsc(campaignId).stream()
                .map(mapper::toPublicationResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<PublicationResponse> getPublications(Long campaignId,
                                                             PublicationStatus status,
                                                             SocialPlatform platform,
                                                             LocalDateTime from,
                                                             LocalDateTime to,
                                                             Pageable pageable) {
        String currentEmail = securityUtils.getCurrentUserEmail();
        boolean isAdmin = securityUtils.isAdmin();

        Specification<ScheduledPublication> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<ScheduledPublication, MarketingCampaign> campaignJoin = root.join("campaign");
            Join<ScheduledPublication, SocialAccount> accountJoin = root.join("socialAccount");

            if (!isAdmin) {
                predicates.add(cb.equal(cb.lower(campaignJoin.get("ownerEmail")), currentEmail.toLowerCase()));
            }
            if (campaignId != null) {
                predicates.add(cb.equal(campaignJoin.get("id"), campaignId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (platform != null) {
                predicates.add(cb.equal(accountJoin.get("platform"), platform));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("scheduledDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("scheduledDate"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return mapper.toPageResponse(publicationRepository.findAll(spec, pageable), mapper::toPublicationResponse);
    }

    @Transactional(readOnly = true)
    public PublicationResponse getPublicationById(Long id) {
        return mapper.toPublicationResponse(getOwnedPublicationEntity(id));
    }

    @Transactional
    public PublicationResponse updatePublication(Long id, UpdatePublicationRequest request) {
        ScheduledPublication publication = getOwnedPublicationEntity(id);
        if (publication.getStatus() == PublicationStatus.PUBLISHED
                || publication.getStatus() == PublicationStatus.PUBLISHING
                || publication.getStatus() == PublicationStatus.CANCELLED) {
            throw new BusinessConflictException("Impossible de modifier une publication deja publiee, en cours de diffusion ou annulee");
        }

        LocalDateTime newDate = request.resolveScheduledDate();
        if (newDate != null) {
            validateScheduledDate(newDate, publication.getCampaign());
            publication.schedulePublication(newDate);
        }
        if (request.getSocialAccountId() != null) {
            SocialAccount account = socialAccountService.getOwnedSocialAccountEntity(request.getSocialAccountId());
            validateSocialAccountForCampaign(account, publication.getCampaign());
            publication.setSocialAccount(account);
        }
        if (request.getContentId() != null) {
            MarketingContent content = contentService.getOwnedContentEntity(request.getContentId());
            if (!content.getCampaign().getId().equals(publication.getCampaign().getId())) {
                throw new BadRequestException("Le contenu doit appartenir a la meme campagne que la publication");
            }
            publication.setContent(content);
        }
        if (request.getCaption() != null) {
            publication.setCaption(request.getCaption());
        }

        return mapper.toPublicationResponse(publicationRepository.save(publication));
    }

    public PublicationResponse publishPublication(Long id) {
        ScheduledPublication claimed = dispatchExecutor.claimForManualPublish(id);
        return dispatchAndComplete(claimed).response();
    }

    @Transactional
    public PublicationResponse cancelPublication(Long id) {
        ScheduledPublication publication = getOwnedPublicationEntity(id);
        if (publication.getStatus() == PublicationStatus.PUBLISHED) {
            throw new BusinessConflictException("Impossible d'annuler une publication deja publiee");
        }
        if (publication.getStatus() == PublicationStatus.PUBLISHING) {
            throw new BusinessConflictException("Impossible d'annuler une publication en cours de diffusion");
        }
        if (publication.getStatus() == PublicationStatus.CANCELLED) {
            throw new BusinessConflictException("Cette publication est deja annulee");
        }

        publication.cancelPublication();
        return mapper.toPublicationResponse(publicationRepository.save(publication));
    }

    @Transactional
    public void deletePublication(Long id) {
        ScheduledPublication publication = getOwnedPublicationEntity(id);
        if (publication.getStatus() == PublicationStatus.PUBLISHING) {
            throw new BusinessConflictException("Impossible de supprimer une publication en cours de diffusion");
        }
        publicationRepository.delete(publication);
    }

    @Scheduled(fixedDelayString = "${marketing.scheduler.fixed-delay-ms:60000}")
    public void processDuePublications() {
        if (!schedulerEnabled) {
            return;
        }
        int published = publishDueScheduledPublications();
        if (published > 0) {
            log.info("Scheduler Marketing : {} publication(s) planifiee(s) publiee(s) automatiquement", published);
        }
    }

    public int publishDueScheduledPublications() {
        int recovered = dispatchExecutor.recoverStalePublishing(LocalDateTime.now().minusSeconds(stalePublishingSeconds));
        if (recovered > 0) {
            log.warn("Scheduler Marketing : {} publication(s) bloquee(s) en etat PUBLISHING marquee(s) FAILED", recovered);
        }

        List<Long> dueIds = publicationRepository.findDueIdsForPublishing(
                PublicationStatus.SCHEDULED, LocalDateTime.now());
        int publishedCount = 0;
        for (Long id : dueIds) {
            ScheduledPublication claimed = dispatchExecutor.claimDuePublication(id);
            if (claimed == null) {
                continue;
            }
            if (dispatchAndComplete(claimed).published()) {
                publishedCount++;
            }
        }
        return publishedCount;
    }

    private PublicationDispatchExecutor.CompletionResult dispatchAndComplete(ScheduledPublication claimed) {
        SocialMediaIntegrationClient.DispatchResult result;
        try {
            result = socialIntegrationClient.publish(claimed);
        } catch (RuntimeException ex) {
            log.error("Erreur technique lors de la diffusion de la publication {} : {}", claimed.getId(), ex.getMessage(), ex);
            result = new SocialMediaIntegrationClient.DispatchResult(
                    false, null, "Erreur technique de diffusion : " + ex.getMessage(), false
            );
        }
        return dispatchExecutor.completeDispatch(claimed.getId(), result);
    }

    public ScheduledPublication getOwnedPublicationEntity(Long id) {
        ScheduledPublication publication = publicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Publication planifiee introuvable : id=" + id));
        securityUtils.assertOwnership(publication.getCampaign().getOwnerEmail());
        return publication;
    }

    private void validateScheduledDate(LocalDateTime scheduledDate, MarketingCampaign campaign) {
        if (scheduledDate == null) {
            throw new BadRequestException("La date de planification (scheduledDate ou publishAt) est obligatoire");
        }
        if (scheduledDate.isBefore(LocalDateTime.now().minusMinutes(1))) {
            throw new BadRequestException("La date de planification ne peut pas etre dans le passe");
        }
        LocalDate targetDay = scheduledDate.toLocalDate();
        if (campaign.getStartDate() != null && targetDay.isBefore(campaign.getStartDate())) {
            throw new BadRequestException("La date de publication doit etre posterieure ou egale au debut de la campagne (" + campaign.getStartDate() + ")");
        }
        if (campaign.getEndDate() != null && targetDay.isAfter(campaign.getEndDate())) {
            throw new BadRequestException("La date de publication ne peut pas depasser la fin de la campagne (" + campaign.getEndDate() + ")");
        }
    }

    private MarketingContent resolveContent(MarketingCampaign campaign, SchedulePublicationRequest request) {
        if (request.getContentId() != null) {
            MarketingContent existing = contentService.getOwnedContentEntity(request.getContentId());
            if (!existing.getCampaign().getId().equals(campaign.getId())) {
                throw new BadRequestException("Le contenu specifie n'appartient pas a cette campagne");
            }
            return existing;
        }
        if (request.getContent() != null && !request.getContent().isBlank()) {
            MarketingContent created = new MarketingContent();
            String trimmed = request.getContent().trim();
            String resolvedTitle = request.getTitle() != null && !request.getTitle().isBlank()
                    ? request.getTitle().trim()
                    : (trimmed.length() > 60 ? trimmed.substring(0, 60) + "..." : trimmed);
            created.createContent(
                    campaign,
                    resolvedTitle,
                    trimmed,
                    request.getMediaUrl() != null && !request.getMediaUrl().isBlank() ? request.getMediaUrl().trim() : null,
                    request.getContentType() != null ? request.getContentType() : ContentType.POST
            );
            return contentRepository.save(created);
        }
        throw new BadRequestException("contentId ou content doit etre fourni pour planifier une publication");
    }

    private SocialAccount resolveSocialAccount(MarketingCampaign campaign, SchedulePublicationRequest request) {
        if (request.getSocialAccountId() != null) {
            SocialAccount account = socialAccountService.getOwnedSocialAccountEntity(request.getSocialAccountId());
            validateSocialAccountForCampaign(account, campaign);
            return account;
        }
        if (request.getPlatform() != null) {
            return socialAccountService.findOrAutoConnectForPlatform(
                    campaign.getOwnerEmail(), request.getPlatform(), request.getAccountName());
        }
        throw new BadRequestException("socialAccountId ou platform doit etre fourni pour planifier une publication");
    }

    private void validateSocialAccountForCampaign(SocialAccount account, MarketingCampaign campaign) {
        if (!account.getOwnerEmail().equalsIgnoreCase(campaign.getOwnerEmail())) {
            throw new BusinessConflictException(
                    "Isolation vendeur : le compte social specifie doit appartenir au proprietaire de la campagne");
        }
        if (!Boolean.TRUE.equals(account.getConnected())) {
            throw new BusinessConflictException("Le compte social selectionne est deconnecte");
        }
    }
}
