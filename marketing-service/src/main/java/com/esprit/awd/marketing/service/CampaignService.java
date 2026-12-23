package com.esprit.awd.marketing.service;

import com.esprit.awd.marketing.dto.CampaignPatchRequest;
import com.esprit.awd.marketing.dto.CampaignRequest;
import com.esprit.awd.marketing.dto.CampaignResponse;
import com.esprit.awd.marketing.dto.PageResponse;
import com.esprit.awd.marketing.mapper.MarketingMapper;
import com.esprit.awd.marketing.entity.CampaignStatus;
import com.esprit.awd.marketing.entity.MarketingCampaign;
import com.esprit.awd.marketing.event.MarketingEventPublisher;
import com.esprit.awd.marketing.exception.BadRequestException;
import com.esprit.awd.marketing.exception.BusinessConflictException;
import com.esprit.awd.marketing.exception.ResourceNotFoundException;
import com.esprit.awd.marketing.integration.StoreServiceClient;
import com.esprit.awd.marketing.repository.MarketingCampaignRepository;
import com.esprit.awd.marketing.repository.ScheduledPublicationRepository;
import com.esprit.awd.marketing.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class CampaignService {

    private final MarketingCampaignRepository campaignRepository;
    private final ScheduledPublicationRepository publicationRepository;
    private final SecurityUtils securityUtils;
    private final MarketingMapper mapper;
    private final MarketingEventPublisher eventPublisher;
    private final StoreServiceClient storeServiceClient;

    public CampaignService(MarketingCampaignRepository campaignRepository,
                           ScheduledPublicationRepository publicationRepository,
                           SecurityUtils securityUtils,
                           MarketingMapper mapper,
                           MarketingEventPublisher eventPublisher,
                           StoreServiceClient storeServiceClient) {
        this.campaignRepository = campaignRepository;
        this.publicationRepository = publicationRepository;
        this.securityUtils = securityUtils;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
        this.storeServiceClient = storeServiceClient;
    }

    @Transactional
    public CampaignResponse createCampaign(CampaignRequest request) {
        validateBudget(request.getBudget());
        validateDateRange(request.getStartDate(), request.getEndDate());
        storeServiceClient.validateStoreExistsIfEnabled(request.getStoreId());

        MarketingCampaign campaign = new MarketingCampaign();
        campaign.createCampaign(
                request.getStoreId(),
                securityUtils.getCurrentUserEmail(),
                request.getName().trim(),
                normalizeChannel(request.getChannel()),
                request.resolveObjective(),
                request.getBudget() != null ? request.getBudget() : BigDecimal.ZERO,
                request.getStartDate(),
                request.getEndDate(),
                request.getStatus() != null ? request.getStatus() : CampaignStatus.DRAFT
        );

        MarketingCampaign saved = campaignRepository.save(campaign);
        eventPublisher.enqueueCampaignCreated(saved);
        if (saved.getStatus() == CampaignStatus.ACTIVE) {
            eventPublisher.enqueueCampaignScheduled(saved);
        } else if (saved.getStatus() == CampaignStatus.COMPLETED) {
            eventPublisher.enqueueCampaignPublished(saved);
        }
        return mapper.toCampaignResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<CampaignResponse> getCampaigns(CampaignStatus status,
                                                       String channel,
                                                       Long storeId,
                                                       String search,
                                                       Pageable pageable) {
        String currentEmail = securityUtils.getCurrentUserEmail();
        boolean isAdmin = securityUtils.isAdmin();

        Specification<MarketingCampaign> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!isAdmin) {
                predicates.add(cb.equal(cb.lower(root.get("ownerEmail")), currentEmail.toLowerCase()));
            }
            if (storeId != null) {
                predicates.add(cb.equal(root.get("storeId"), storeId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (channel != null && !channel.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("channel")), channel.trim().toUpperCase()));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("objective"), "")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return mapper.toPageResponse(campaignRepository.findAll(spec, pageable), mapper::toCampaignResponse);
    }

    @Transactional(readOnly = true)
    public CampaignResponse getCampaignById(Long id) {
        return mapper.toCampaignResponse(getOwnedCampaignEntity(id));
    }

    @Transactional
    public CampaignResponse updateCampaign(Long id, CampaignRequest request) {
        validateBudget(request.getBudget());
        validateDateRange(request.getStartDate(), request.getEndDate());
        storeServiceClient.validateStoreExistsIfEnabled(request.getStoreId());

        MarketingCampaign campaign = getOwnedCampaignEntity(id);
        CampaignStatus previousStatus = campaign.getStatus();
        CampaignStatus nextStatus = request.getStatus() != null ? request.getStatus() : previousStatus;
        validateStatusTransition(previousStatus, nextStatus);

        if (request.getStoreId() != null) {
            campaign.setStoreId(request.getStoreId());
        }
        campaign.updateCampaign(
                request.getName().trim(),
                normalizeChannel(request.getChannel()),
                request.resolveObjective(),
                request.getBudget(),
                request.getStartDate(),
                request.getEndDate(),
                nextStatus
        );

        MarketingCampaign saved = campaignRepository.save(campaign);
        emitTransitionEventIfNeeded(previousStatus, saved);
        return mapper.toCampaignResponse(saved);
    }

    @Transactional
    public CampaignResponse patchCampaign(Long id, CampaignPatchRequest request) {
        validateBudget(request.getBudget());
        storeServiceClient.validateStoreExistsIfEnabled(request.getStoreId());

        MarketingCampaign campaign = getOwnedCampaignEntity(id);
        CampaignStatus previousStatus = campaign.getStatus();
        CampaignStatus nextStatus = request.getStatus() != null ? request.getStatus() : previousStatus;
        validateStatusTransition(previousStatus, nextStatus);

        LocalDate nextStart = request.getStartDate() != null ? request.getStartDate() : campaign.getStartDate();
        LocalDate nextEnd = request.getEndDate() != null ? request.getEndDate() : campaign.getEndDate();
        validateDateRange(nextStart, nextEnd);

        if (request.getStoreId() != null) {
            campaign.setStoreId(request.getStoreId());
        }
        campaign.updateCampaign(
                request.getName(),
                request.getChannel() != null ? normalizeChannel(request.getChannel()) : null,
                request.resolveObjective(),
                request.getBudget(),
                nextStart,
                nextEnd,
                nextStatus
        );

        MarketingCampaign saved = campaignRepository.save(campaign);
        emitTransitionEventIfNeeded(previousStatus, saved);
        return mapper.toCampaignResponse(saved);
    }

    @Transactional
    public CampaignResponse updateCampaignStatus(Long id, CampaignStatus nextStatus) {
        if (nextStatus == null) {
            throw new BadRequestException("Le statut cible est obligatoire");
        }
        MarketingCampaign campaign = getOwnedCampaignEntity(id);
        CampaignStatus previousStatus = campaign.getStatus();
        validateStatusTransition(previousStatus, nextStatus);
        campaign.setStatus(nextStatus);

        MarketingCampaign saved = campaignRepository.save(campaign);
        emitTransitionEventIfNeeded(previousStatus, saved);
        return mapper.toCampaignResponse(saved);
    }

    @Transactional
    public void deleteCampaign(Long id) {
        MarketingCampaign campaign = getOwnedCampaignEntity(id);
        if (publicationRepository.countByCampaignId(id) > 0) {
            throw new BusinessConflictException(
                    "Impossible de supprimer une campagne associee a des publications planifiees ou publiees. Supprimez d'abord les publications associees."
            );
        }
        campaign.deleteCampaign();
        campaignRepository.delete(campaign);
    }

    public MarketingCampaign getOwnedCampaignEntity(Long id) {
        MarketingCampaign campaign = campaignRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Campagne marketing introuvable : id=" + id));
        securityUtils.assertOwnership(campaign.getOwnerEmail());
        return campaign;
    }

    private void emitTransitionEventIfNeeded(CampaignStatus previousStatus, MarketingCampaign saved) {
        if (previousStatus != saved.getStatus()) {
            if (saved.getStatus() == CampaignStatus.ACTIVE) {
                eventPublisher.enqueueCampaignScheduled(saved);
            } else if (saved.getStatus() == CampaignStatus.COMPLETED) {
                eventPublisher.enqueueCampaignPublished(saved);
            }
        }
    }

    private void validateStatusTransition(CampaignStatus from, CampaignStatus to) {
        if (from == null || to == null || from == to) {
            return;
        }
        if (from == CampaignStatus.COMPLETED || from == CampaignStatus.CANCELLED) {
            throw new BusinessConflictException(
                    "Transition de statut interdite pour une campagne deja terminee ou annulee (" + from + " -> " + to + ")"
            );
        }
    }

    private void validateBudget(BigDecimal budget) {
        if (budget != null && budget.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Le budget de la campagne doit etre positif ou nul");
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BadRequestException("La date de fin de la campagne doit etre posterieure ou egale a la date de debut");
        }
    }

    private String normalizeChannel(String channel) {
        if (channel == null || channel.isBlank()) {
            return "OMNICHANNEL";
        }
        return channel.trim().toUpperCase();
    }
}
