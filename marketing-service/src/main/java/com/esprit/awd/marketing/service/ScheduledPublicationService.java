package com.esprit.awd.marketing.service;

import com.esprit.awd.marketing.dto.MarketingMapper;
import com.esprit.awd.marketing.dto.PublicationResponse;
import com.esprit.awd.marketing.dto.SchedulePublicationRequest;
import com.esprit.awd.marketing.dto.UpdatePublicationRequest;
import com.esprit.awd.marketing.entity.*;
import com.esprit.awd.marketing.event.MarketingEventPublisher;
import com.esprit.awd.marketing.exception.BadRequestException;
import com.esprit.awd.marketing.exception.BusinessConflictException;
import com.esprit.awd.marketing.exception.ResourceNotFoundException;
import com.esprit.awd.marketing.integration.SocialMediaIntegrationClient;
import com.esprit.awd.marketing.repository.MarketingContentRepository;
import com.esprit.awd.marketing.repository.ScheduledPublicationRepository;
import com.esprit.awd.marketing.security.SecurityUtils;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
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
    private final MarketingEventPublisher eventPublisher;
    private final SocialMediaIntegrationClient socialIntegrationClient;

    @Value("${marketing.scheduler.enabled:true}")
    private boolean schedulerEnabled;

    public ScheduledPublicationService(ScheduledPublicationRepository publicationRepository,
                                       MarketingContentRepository contentRepository,
                                       CampaignService campaignService,
                                       MarketingContentService contentService,
                                       SocialAccountService socialAccountService,
                                       SecurityUtils securityUtils,
                                       MarketingMapper mapper,
                                       MarketingEventPublisher eventPublisher,
                                       SocialMediaIntegrationClient socialIntegrationClient) {
        this.publicationRepository = publicationRepository;
        this.contentRepository = contentRepository;
        this.campaignService = campaignService;
        this.contentService = contentService;
        this.socialAccountService = socialAccountService;
        this.securityUtils = securityUtils;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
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
        SocialAccount socialAccount = resolveSocialAccount(campaign.getOwnerEmail(), request);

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
    public Page<PublicationResponse> getPublications(Long campaignId,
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

        return publicationRepository.findAll(spec, pageable).map(mapper::toPublicationResponse);
    }

    @Transactional(readOnly = true)
    public PublicationResponse getPublicationById(Long id) {
        return mapper.toPublicationResponse(getOwnedPublicationEntity(id));
    }

    @Transactional
    public PublicationResponse updatePublication(Long id, UpdatePublicationRequest request) {
        ScheduledPublication publication = getOwnedPublicationEntity(id);
        if (publication.getStatus() == PublicationStatus.PUBLISHED || publication.getStatus() == PublicationStatus.CANCELLED) {
            throw new BusinessConflictException("Impossible de modifier une publication deja publiee ou annulee");
        }

        LocalDateTime newDate = request.resolveScheduledDate();
        if (newDate != null) {
            validateScheduledDate(newDate, publication.getCampaign());
            publication.schedulePublication(newDate);
        }
        if (request.getSocialAccountId() != null) {
            SocialAccount account = socialAccountService.getOwnedSocialAccountEntity(request.getSocialAccountId());
            if (!Boolean.TRUE.equals(account.getConnected())) {
                throw new BusinessConflictException("Le compte social selectionne est deconnecte");
            }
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

    @Transactional
    public PublicationResponse publishPublication(Long id) {
        ScheduledPublication publication = getOwnedPublicationEntity(id);
        if (publication.getStatus() == PublicationStatus.PUBLISHED) {
            throw new BusinessConflictException("Cette publication est deja publiee");
        }
        if (publication.getStatus() == PublicationStatus.CANCELLED) {
            throw new BusinessConflictException("Impossible de publier une publication annulee");
        }
        if (!Boolean.TRUE.equals(publication.getSocialAccount().getConnected())) {
            throw new BusinessConflictException("Le compte social cible est deconnecte : impossible de publier");
        }

        executeDispatchAndPersist(publication);
        return mapper.toPublicationResponse(publication);
    }

    @Transactional
    public PublicationResponse cancelPublication(Long id) {
        ScheduledPublication publication = getOwnedPublicationEntity(id);
        if (publication.getStatus() == PublicationStatus.PUBLISHED) {
            throw new BusinessConflictException("Impossible d'annuler une publication deja publiee");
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
        publicationRepository.delete(publication);
    }

    @Scheduled(fixedDelayString = "${marketing.scheduler.fixed-delay-ms:60000}")
    @Transactional
    public void processDuePublications() {
        if (!schedulerEnabled) {
            return;
        }
        int published = publishDueScheduledPublications();
        if (published > 0) {
            log.info("Scheduler Marketing : {} publication(s) planifiee(s) publiee(s) automatiquement", published);
        }
    }

    @Transactional
    public int publishDueScheduledPublications() {
        List<ScheduledPublication> duePosts = publicationRepository.findByStatusAndScheduledDateLessThanEqual(
                PublicationStatus.SCHEDULED, LocalDateTime.now());
        int publishedCount = 0;
        for (ScheduledPublication post : duePosts) {
            if (!Boolean.TRUE.equals(post.getSocialAccount().getConnected())) {
                post.markFailed("Compte social deconnecte au moment de la diffusion");
                publicationRepository.save(post);
                log.warn("Publication {} marquee FAILED car le compte social {} est deconnecte",
                        post.getId(), post.getSocialAccount().getId());
                continue;
            }
            if (executeDispatchAndPersist(post)) {
                publishedCount++;
            }
        }
        return publishedCount;
    }

    private boolean executeDispatchAndPersist(ScheduledPublication publication) {
        SocialMediaIntegrationClient.DispatchResult result = socialIntegrationClient.publish(publication);
        if (!result.success()) {
            publication.markFailed(result.message());
            publicationRepository.save(publication);
            log.warn("Echec de diffusion de la publication {} sur {} : {}",
                    publication.getId(), publication.getSocialAccount().getPlatform(), result.message());
            return false;
        }
        publication.setExternalPostId(result.externalPostId());
        publication.publishContent();
        ScheduledPublication saved = publicationRepository.save(publication);
        eventPublisher.enqueuePostPublished(saved);
        return true;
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

    private SocialAccount resolveSocialAccount(String ownerEmail, SchedulePublicationRequest request) {
        if (request.getSocialAccountId() != null) {
            SocialAccount account = socialAccountService.getOwnedSocialAccountEntity(request.getSocialAccountId());
            if (!Boolean.TRUE.equals(account.getConnected())) {
                throw new BusinessConflictException("Le compte social specifie est deconnecte");
            }
            return account;
        }
        if (request.getPlatform() != null) {
            return socialAccountService.findOrAutoConnectForPlatform(ownerEmail, request.getPlatform(), request.getAccountName());
        }
        throw new BadRequestException("socialAccountId ou platform doit etre fourni pour planifier une publication");
    }
}
