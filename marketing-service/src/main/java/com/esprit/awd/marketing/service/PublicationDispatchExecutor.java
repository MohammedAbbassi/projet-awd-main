package com.esprit.awd.marketing.service;

import com.esprit.awd.marketing.dto.PublicationResponse;
import com.esprit.awd.marketing.entity.CampaignStatus;
import com.esprit.awd.marketing.entity.PublicationStatus;
import com.esprit.awd.marketing.entity.ScheduledPublication;
import com.esprit.awd.marketing.event.MarketingEventPublisher;
import com.esprit.awd.marketing.exception.BusinessConflictException;
import com.esprit.awd.marketing.exception.ResourceNotFoundException;
import com.esprit.awd.marketing.integration.SocialMediaIntegrationClient;
import com.esprit.awd.marketing.mapper.MarketingMapper;
import com.esprit.awd.marketing.repository.ScheduledPublicationRepository;
import com.esprit.awd.marketing.security.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Gere les transitions transactionnelles atomiques de publication dans des transactions REQUIRES_NEW
 * afin d'eviter tout appel reseau externe a l'interieur d'une transaction DB longue et de prevenir les doublons.
 */
@Component
public class PublicationDispatchExecutor {

    private static final Logger log = LoggerFactory.getLogger(PublicationDispatchExecutor.class);

    public record CompletionResult(boolean published, PublicationResponse response) {}

    private final ScheduledPublicationRepository publicationRepository;
    private final SecurityUtils securityUtils;
    private final MarketingMapper mapper;
    private final MarketingEventPublisher eventPublisher;

    public PublicationDispatchExecutor(ScheduledPublicationRepository publicationRepository,
                                       SecurityUtils securityUtils,
                                       MarketingMapper mapper,
                                       MarketingEventPublisher eventPublisher) {
        this.publicationRepository = publicationRepository;
        this.securityUtils = securityUtils;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ScheduledPublication claimForManualPublish(Long id) {
        ScheduledPublication publication = publicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Publication planifiee introuvable : id=" + id));
        securityUtils.assertOwnership(publication.getCampaign().getOwnerEmail());

        validateCampaignPublishable(publication.getCampaign().getStatus());

        if (publication.getStatus() == PublicationStatus.PUBLISHED) {
            throw new BusinessConflictException("Cette publication est deja publiee");
        }
        if (publication.getStatus() == PublicationStatus.PUBLISHING) {
            throw new BusinessConflictException("Cette publication est deja en cours de diffusion");
        }
        if (publication.getStatus() == PublicationStatus.CANCELLED) {
            throw new BusinessConflictException("Impossible de publier une publication annulee");
        }
        if (!Boolean.TRUE.equals(publication.getSocialAccount().getConnected())) {
            throw new BusinessConflictException("Le compte social cible est deconnecte : impossible de publier");
        }

        int claimed = publicationRepository.claimForPublishing(
                id,
                PublicationStatus.PUBLISHING,
                List.of(PublicationStatus.DRAFT, PublicationStatus.SCHEDULED, PublicationStatus.FAILED),
                LocalDateTime.now()
        );
        if (claimed == 0) {
            throw new BusinessConflictException("Cette publication est deja en cours de diffusion ou a deja ete publiee");
        }

        return publicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Publication planifiee introuvable apres verrouillage : id=" + id));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ScheduledPublication claimDuePublication(Long id) {
        ScheduledPublication post = publicationRepository.findWithDetailsById(id).orElse(null);
        if (post == null || post.getStatus() != PublicationStatus.SCHEDULED) {
            return null;
        }

        CampaignStatus campaignStatus = post.getCampaign().getStatus();
        if (campaignStatus == CampaignStatus.PAUSED) {
            log.debug("Publication {} ignoree car la campagne {} est en pause", post.getId(), post.getCampaign().getId());
            return null;
        }
        if (campaignStatus == CampaignStatus.CANCELLED) {
            post.cancelPublication();
            publicationRepository.save(post);
            log.info("Publication {} annulee automatiquement car la campagne {} est annulee",
                    post.getId(), post.getCampaign().getId());
            return null;
        }
        if (campaignStatus == CampaignStatus.COMPLETED) {
            post.markFailed("Campagne terminee : diffusion automatique bloquee");
            publicationRepository.save(post);
            log.warn("Publication {} marquee FAILED car la campagne {} est terminee",
                    post.getId(), post.getCampaign().getId());
            return null;
        }

        if (!Boolean.TRUE.equals(post.getSocialAccount().getConnected())) {
            post.markFailed("Compte social deconnecte au moment de la diffusion");
            publicationRepository.save(post);
            log.warn("Publication {} marquee FAILED car le compte social {} est deconnecte",
                    post.getId(), post.getSocialAccount().getId());
            return null;
        }

        int claimed = publicationRepository.claimForPublishing(
                id,
                PublicationStatus.PUBLISHING,
                List.of(PublicationStatus.SCHEDULED),
                LocalDateTime.now()
        );
        if (claimed == 0) {
            return null;
        }

        return publicationRepository.findWithDetailsById(id).orElse(null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CompletionResult completeDispatch(Long publicationId, SocialMediaIntegrationClient.DispatchResult result) {
        ScheduledPublication publication = publicationRepository.findWithDetailsById(publicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Publication planifiee introuvable : id=" + publicationId));

        if (result == null || !result.success()) {
            String message = result != null ? result.message() : "Erreur inconnue lors de la diffusion sociale";
            publication.markFailed(message);
            ScheduledPublication saved = publicationRepository.save(publication);
            log.warn("Echec de diffusion de la publication {} sur {} : {}",
                    saved.getId(), saved.getSocialAccount().getPlatform(), message);
            return new CompletionResult(false, mapper.toPublicationResponse(saved));
        }

        publication.setExternalPostId(result.externalPostId());
        publication.publishContent();
        ScheduledPublication saved = publicationRepository.save(publication);
        eventPublisher.enqueuePostPublished(saved);
        return new CompletionResult(true, mapper.toPublicationResponse(saved));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int recoverStalePublishing(LocalDateTime staleBefore) {
        return publicationRepository.recoverStalePublishing(
                PublicationStatus.PUBLISHING,
                PublicationStatus.FAILED,
                staleBefore,
                "Diffusion interrompue (delai depasse en etat PUBLISHING)",
                LocalDateTime.now()
        );
    }

    public static void validateCampaignPublishable(CampaignStatus campaignStatus) {
        if (campaignStatus == CampaignStatus.CANCELLED
                || campaignStatus == CampaignStatus.COMPLETED
                || campaignStatus == CampaignStatus.PAUSED) {
            throw new BusinessConflictException("Impossible de publier sur une campagne en pause, terminee ou annulee");
        }
    }
}
