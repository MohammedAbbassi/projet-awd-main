package com.esprit.awd.marketing.service;

import com.esprit.awd.marketing.dto.ContentPatchRequest;
import com.esprit.awd.marketing.dto.ContentRequest;
import com.esprit.awd.marketing.dto.ContentResponse;
import com.esprit.awd.marketing.dto.PageResponse;
import com.esprit.awd.marketing.entity.ContentType;
import com.esprit.awd.marketing.entity.MarketingCampaign;
import com.esprit.awd.marketing.entity.MarketingContent;
import com.esprit.awd.marketing.exception.BadRequestException;
import com.esprit.awd.marketing.exception.BusinessConflictException;
import com.esprit.awd.marketing.exception.ResourceNotFoundException;
import com.esprit.awd.marketing.mapper.MarketingMapper;
import com.esprit.awd.marketing.repository.MarketingContentRepository;
import com.esprit.awd.marketing.repository.ScheduledPublicationRepository;
import com.esprit.awd.marketing.security.SecurityUtils;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@Service
public class MarketingContentService {

    private final MarketingContentRepository contentRepository;
    private final ScheduledPublicationRepository publicationRepository;
    private final CampaignService campaignService;
    private final SecurityUtils securityUtils;
    private final MarketingMapper mapper;

    public MarketingContentService(MarketingContentRepository contentRepository,
                                   ScheduledPublicationRepository publicationRepository,
                                   CampaignService campaignService,
                                   SecurityUtils securityUtils,
                                   MarketingMapper mapper) {
        this.contentRepository = contentRepository;
        this.publicationRepository = publicationRepository;
        this.campaignService = campaignService;
        this.securityUtils = securityUtils;
        this.mapper = mapper;
    }

    @Transactional
    public ContentResponse createContent(Long campaignId, ContentRequest request) {
        validateMediaUrl(request.getMediaUrl());
        MarketingCampaign campaign = campaignService.getOwnedCampaignEntity(campaignId);

        MarketingContent content = new MarketingContent();
        content.createContent(
                campaign,
                request.getTitle().trim(),
                request.getDescription(),
                normalizeUrl(request.getMediaUrl()),
                request.getContentType() != null ? request.getContentType() : ContentType.POST
        );

        return mapper.toContentResponse(contentRepository.save(content));
    }

    @Transactional(readOnly = true)
    public List<ContentResponse> getContentsByCampaign(Long campaignId) {
        campaignService.getOwnedCampaignEntity(campaignId);
        return contentRepository.findByCampaignIdOrderByCreatedAtDesc(campaignId).stream()
                .map(mapper::toContentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ContentResponse> getMyContents(Long campaignId,
                                                     ContentType contentType,
                                                     String search,
                                                     Pageable pageable) {
        String currentEmail = securityUtils.getCurrentUserEmail();
        boolean isAdmin = securityUtils.isAdmin();

        Specification<MarketingContent> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<MarketingContent, MarketingCampaign> campaignJoin = root.join("campaign");
            if (!isAdmin) {
                predicates.add(cb.equal(cb.lower(campaignJoin.get("ownerEmail")), currentEmail.toLowerCase()));
            }
            if (campaignId != null) {
                predicates.add(cb.equal(campaignJoin.get("id"), campaignId));
            }
            if (contentType != null) {
                predicates.add(cb.equal(root.get("contentType"), contentType));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return mapper.toPageResponse(contentRepository.findAll(spec, pageable), mapper::toContentResponse);
    }

    @Transactional(readOnly = true)
    public ContentResponse getContentById(Long id) {
        return mapper.toContentResponse(getOwnedContentEntity(id));
    }

    @Transactional
    public ContentResponse editContent(Long id, ContentRequest request) {
        validateMediaUrl(request.getMediaUrl());
        MarketingContent content = getOwnedContentEntity(id);
        content.editContent(
                request.getTitle().trim(),
                request.getDescription(),
                normalizeUrl(request.getMediaUrl()),
                request.getContentType()
        );
        return mapper.toContentResponse(contentRepository.save(content));
    }

    @Transactional
    public ContentResponse patchContent(Long id, ContentPatchRequest request) {
        if (request.getMediaUrl() != null) {
            validateMediaUrl(request.getMediaUrl());
        }
        MarketingContent content = getOwnedContentEntity(id);
        if (request.getTitle() != null && request.getTitle().isBlank()) {
            throw new BadRequestException("Le titre du contenu ne peut pas etre vide");
        }
        String nextTitle = request.getTitle() != null ? request.getTitle().trim() : content.getTitle();
        String nextDescription = request.getDescription() != null ? request.getDescription() : content.getDescription();
        String nextMediaUrl = request.getMediaUrl() != null ? normalizeUrl(request.getMediaUrl()) : content.getMediaUrl();
        ContentType nextType = request.getContentType() != null ? request.getContentType() : content.getContentType();

        content.editContent(nextTitle, nextDescription, nextMediaUrl, nextType);
        return mapper.toContentResponse(contentRepository.save(content));
    }

    @Transactional
    public void deleteContent(Long id) {
        MarketingContent content = getOwnedContentEntity(id);
        if (publicationRepository.countByContentId(id) > 0) {
            throw new BusinessConflictException(
                    "Impossible de supprimer un contenu deja reference par des publications. Supprimez d'abord ces publications."
            );
        }
        contentRepository.delete(content);
    }

    public MarketingContent getOwnedContentEntity(Long id) {
        MarketingContent content = contentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contenu marketing introuvable : id=" + id));
        securityUtils.assertOwnership(content.getCampaign().getOwnerEmail());
        return content;
    }

    static void validateMediaUrl(String mediaUrl) {
        if (mediaUrl == null || mediaUrl.isBlank()) {
            return;
        }
        try {
            URI uri = URI.create(mediaUrl.trim());
            String scheme = uri.getScheme();
            if (scheme == null || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) || uri.getHost() == null) {
                throw new BadRequestException("mediaUrl doit etre une URL HTTP/HTTPS valide");
            }
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("mediaUrl doit etre une URL HTTP/HTTPS valide");
        }
    }

    private String normalizeUrl(String mediaUrl) {
        return mediaUrl != null && !mediaUrl.isBlank() ? mediaUrl.trim() : null;
    }
}
