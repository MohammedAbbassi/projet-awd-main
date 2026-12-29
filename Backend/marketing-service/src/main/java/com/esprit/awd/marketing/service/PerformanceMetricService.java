package com.esprit.awd.marketing.service;

import com.esprit.awd.marketing.dto.*;
import com.esprit.awd.marketing.entity.*;
import com.esprit.awd.marketing.exception.BusinessConflictException;
import com.esprit.awd.marketing.exception.ResourceNotFoundException;
import com.esprit.awd.marketing.mapper.MarketingMapper;
import com.esprit.awd.marketing.repository.MarketingCampaignRepository;
import com.esprit.awd.marketing.repository.PerformanceMetricRepository;
import com.esprit.awd.marketing.repository.ScheduledPublicationRepository;
import com.esprit.awd.marketing.repository.SocialAccountRepository;
import com.esprit.awd.marketing.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class PerformanceMetricService {

    private final PerformanceMetricRepository metricRepository;
    private final ScheduledPublicationService publicationService;
    private final CampaignService campaignService;
    private final MarketingCampaignRepository campaignRepository;
    private final ScheduledPublicationRepository publicationRepository;
    private final SocialAccountRepository socialAccountRepository;
    private final SecurityUtils securityUtils;
    private final MarketingMapper mapper;

    public PerformanceMetricService(PerformanceMetricRepository metricRepository,
                                    ScheduledPublicationService publicationService,
                                    CampaignService campaignService,
                                    MarketingCampaignRepository campaignRepository,
                                    ScheduledPublicationRepository publicationRepository,
                                    SocialAccountRepository socialAccountRepository,
                                    SecurityUtils securityUtils,
                                    MarketingMapper mapper) {
        this.metricRepository = metricRepository;
        this.publicationService = publicationService;
        this.campaignService = campaignService;
        this.campaignRepository = campaignRepository;
        this.publicationRepository = publicationRepository;
        this.socialAccountRepository = socialAccountRepository;
        this.securityUtils = securityUtils;
        this.mapper = mapper;
    }

    @Transactional
    public PerformanceMetricResponse recordMetrics(Long publicationId, PerformanceMetricRequest request) {
        ScheduledPublication publication = publicationService.getOwnedPublicationEntity(publicationId);
        if (publication.getStatus() == PublicationStatus.CANCELLED) {
            throw new BusinessConflictException("Impossible d'enregistrer des performances pour une publication annulee");
        }

        PerformanceMetric metric = new PerformanceMetric();
        metric.setPublication(publication);
        metric.setDataSource("MANUAL_ENTRY");
        metric.updateMetric(request.getReach(), request.getLikes(), request.getComments(), request.getShares());

        return mapper.toMetricResponse(metricRepository.save(metric));
    }

    @Transactional
    public PerformanceMetricResponse updateMetrics(Long metricId, PerformanceMetricRequest request) {
        PerformanceMetric metric = getOwnedMetricEntity(metricId);
        metric.updateMetric(request.getReach(), request.getLikes(), request.getComments(), request.getShares());
        return mapper.toMetricResponse(metricRepository.save(metric));
    }

    @Transactional(readOnly = true)
    public PerformanceMetricResponse getMetricById(Long metricId) {
        return mapper.toMetricResponse(getOwnedMetricEntity(metricId));
    }

    @Transactional
    public void deleteMetrics(Long metricId) {
        PerformanceMetric metric = getOwnedMetricEntity(metricId);
        metricRepository.delete(metric);
    }

    private PerformanceMetric getOwnedMetricEntity(Long metricId) {
        PerformanceMetric metric = metricRepository.findById(metricId)
                .orElseThrow(() -> new ResourceNotFoundException("Metrique de performance introuvable : id=" + metricId));
        securityUtils.assertOwnership(metric.getPublication().getCampaign().getOwnerEmail());
        return metric;
    }

    @Transactional(readOnly = true)
    public List<PerformanceMetricResponse> getMetricsByPublication(Long publicationId) {
        publicationService.getOwnedPublicationEntity(publicationId);
        return metricRepository.findByPublicationIdOrderByRecordedAtDesc(publicationId).stream()
                .map(mapper::toMetricResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CampaignPerformanceResponse getCampaignPerformance(Long campaignId) {
        MarketingCampaign campaign = campaignService.getOwnedCampaignEntity(campaignId);
        List<ScheduledPublication> publications = publicationRepository.findByCampaignIdOrderByScheduledDateAsc(campaignId);
        List<PerformanceMetric> metrics = metricRepository.findByPublicationCampaignId(campaignId);

        AggregatedStats stats = aggregateStats(publications, metrics);

        CampaignPerformanceResponse response = new CampaignPerformanceResponse();
        response.setCampaignId(campaign.getId());
        response.setCampaignName(campaign.getName());
        response.setStatus(campaign.getStatus());
        response.setTotalPublications(publications.size());
        response.setPublishedCount(countByStatus(publications, PublicationStatus.PUBLISHED));
        response.setScheduledCount(countByStatus(publications, PublicationStatus.SCHEDULED));
        response.setFailedCount(countByStatus(publications, PublicationStatus.FAILED));
        response.setCancelledCount(countByStatus(publications, PublicationStatus.CANCELLED));
        response.setTotalReach(stats.totalReach);
        response.setTotalLikes(stats.totalLikes);
        response.setTotalComments(stats.totalComments);
        response.setTotalShares(stats.totalShares);
        response.setOverallEngagementRate(stats.overallEngagementRate);
        response.setPlatformBreakdown(stats.platformBreakdown);
        return response;
    }

    @Transactional(readOnly = true)
    public MarketingPerformanceOverviewResponse getGlobalOverview() {
        boolean isAdmin = securityUtils.isAdmin();
        String currentEmail = securityUtils.getCurrentUserEmail();

        List<MarketingCampaign> campaigns = isAdmin
                ? campaignRepository.findAll()
                : campaignRepository.findByOwnerEmailIgnoreCase(currentEmail);

        List<ScheduledPublication> publications = isAdmin
                ? publicationRepository.findAllByOrderByScheduledDateAsc()
                : publicationRepository.findByCampaignOwnerEmailIgnoreCaseOrderByScheduledDateAsc(currentEmail);

        List<PerformanceMetric> metrics = isAdmin
                ? metricRepository.findAll()
                : metricRepository.findByPublicationCampaignOwnerEmailIgnoreCase(currentEmail);

        long connectedAccounts = isAdmin
                ? socialAccountRepository.findAll().stream().filter(a -> Boolean.TRUE.equals(a.getConnected())).count()
                : socialAccountRepository.findByOwnerEmailIgnoreCaseAndConnected(currentEmail, true).size();

        AggregatedStats stats = aggregateStats(publications, metrics);

        List<PublicationResponse> topPublications = publications.stream()
                .filter(p -> stats.latestMetricByPubId.containsKey(p.getId()))
                .sorted(Comparator
                        .comparing((ScheduledPublication p) -> stats.latestMetricByPubId.get(p.getId()).getEngagementRate(), Comparator.reverseOrder())
                        .thenComparing(p -> stats.latestMetricByPubId.get(p.getId()).getReach(), Comparator.reverseOrder()))
                .limit(5)
                .map(p -> mapper.toPublicationResponse(p, stats.latestMetricByPubId.get(p.getId())))
                .toList();

        MarketingPerformanceOverviewResponse overview = new MarketingPerformanceOverviewResponse();
        overview.setTotalCampaigns(campaigns.size());
        overview.setActiveCampaigns(campaigns.stream().filter(c -> c.getStatus() == CampaignStatus.ACTIVE).count());
        overview.setConnectedSocialAccounts(connectedAccounts);
        overview.setTotalPublications(publications.size());
        overview.setPublishedPublications(countByStatus(publications, PublicationStatus.PUBLISHED));
        overview.setScheduledPublications(countByStatus(publications, PublicationStatus.SCHEDULED));
        overview.setTotalReach(stats.totalReach);
        overview.setTotalLikes(stats.totalLikes);
        overview.setTotalComments(stats.totalComments);
        overview.setTotalShares(stats.totalShares);
        overview.setOverallEngagementRate(stats.overallEngagementRate);
        overview.setPlatformBreakdown(stats.platformBreakdown);
        overview.setTopPublications(topPublications);
        return overview;
    }

    private AggregatedStats aggregateStats(List<ScheduledPublication> publications, List<PerformanceMetric> metrics) {
        Map<Long, PerformanceMetric> latestByPub = new HashMap<>();
        for (PerformanceMetric metric : metrics) {
            Long pubId = metric.getPublication().getId();
            PerformanceMetric existing = latestByPub.get(pubId);
            if (existing == null || isMoreRecent(metric, existing)) {
                latestByPub.put(pubId, metric);
            }
        }

        long totalReach = 0;
        long totalLikes = 0;
        long totalComments = 0;
        long totalShares = 0;

        Map<SocialPlatform, PlatformAccumulator> byPlatform = new EnumMap<>(SocialPlatform.class);
        for (ScheduledPublication pub : publications) {
            SocialPlatform platform = pub.getSocialAccount().getPlatform();
            PlatformAccumulator acc = byPlatform.computeIfAbsent(platform, k -> new PlatformAccumulator(platform));
            acc.publicationsCount++;
            if (pub.getStatus() == PublicationStatus.PUBLISHED) {
                acc.publishedCount++;
            }
            PerformanceMetric latest = latestByPub.get(pub.getId());
            if (latest != null) {
                acc.reach += latest.getReach();
                acc.likes += latest.getLikes();
                acc.comments += latest.getComments();
                acc.shares += latest.getShares();

                totalReach += latest.getReach();
                totalLikes += latest.getLikes();
                totalComments += latest.getComments();
                totalShares += latest.getShares();
            }
        }

        List<PlatformPerformanceSummary> breakdown = byPlatform.values().stream()
                .map(PlatformAccumulator::toSummary)
                .toList();

        double overallRate = computeEngagementRate(totalReach, totalLikes, totalComments, totalShares);
        return new AggregatedStats(totalReach, totalLikes, totalComments, totalShares, overallRate, breakdown, latestByPub);
    }

    private boolean isMoreRecent(PerformanceMetric candidate, PerformanceMetric current) {
        int cmp = candidate.getRecordedAt().compareTo(current.getRecordedAt());
        if (cmp != 0) {
            return cmp > 0;
        }
        return candidate.getId() > current.getId();
    }

    private long countByStatus(List<ScheduledPublication> publications, PublicationStatus status) {
        return publications.stream().filter(p -> p.getStatus() == status).count();
    }

    private static double computeEngagementRate(long reach, long likes, long comments, long shares) {
        if (reach <= 0) {
            return 0.0;
        }
        double rate = ((likes + comments + shares) * 100.0) / reach;
        return BigDecimal.valueOf(rate).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static class PlatformAccumulator {
        final SocialPlatform platform;
        long publicationsCount;
        long publishedCount;
        long reach;
        long likes;
        long comments;
        long shares;

        PlatformAccumulator(SocialPlatform platform) {
            this.platform = platform;
        }

        PlatformPerformanceSummary toSummary() {
            return new PlatformPerformanceSummary(
                    platform,
                    publicationsCount,
                    publishedCount,
                    reach,
                    likes,
                    comments,
                    shares,
                    computeEngagementRate(reach, likes, comments, shares)
            );
        }
    }

    private record AggregatedStats(
            long totalReach,
            long totalLikes,
            long totalComments,
            long totalShares,
            double overallEngagementRate,
            List<PlatformPerformanceSummary> platformBreakdown,
            Map<Long, PerformanceMetric> latestMetricByPubId
    ) {}
}
