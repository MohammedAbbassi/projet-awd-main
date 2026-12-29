package com.esprit.awd.marketing;

import com.esprit.awd.marketing.dto.CampaignPatchRequest;
import com.esprit.awd.marketing.dto.CampaignRequest;
import com.esprit.awd.marketing.dto.CampaignResponse;
import com.esprit.awd.marketing.entity.CampaignStatus;
import com.esprit.awd.marketing.entity.MarketingCampaign;
import com.esprit.awd.marketing.event.MarketingEventPublisher;
import com.esprit.awd.marketing.exception.BadRequestException;
import com.esprit.awd.marketing.exception.BusinessConflictException;
import com.esprit.awd.marketing.integration.StoreServiceClient;
import com.esprit.awd.marketing.mapper.MarketingMapper;
import com.esprit.awd.marketing.repository.MarketingCampaignRepository;
import com.esprit.awd.marketing.repository.ScheduledPublicationRepository;
import com.esprit.awd.marketing.security.SecurityUtils;
import com.esprit.awd.marketing.service.CampaignService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CampaignServiceUnitTest {

    @Mock
    private MarketingCampaignRepository campaignRepository;

    @Mock
    private ScheduledPublicationRepository publicationRepository;

    @Mock
    private SecurityUtils securityUtils;

    @Mock
    private MarketingEventPublisher eventPublisher;

    @Mock
    private StoreServiceClient storeServiceClient;

    private CampaignService campaignService;

    @BeforeEach
    void setUp() {
        campaignService = new CampaignService(
                campaignRepository,
                publicationRepository,
                securityUtils,
                new MarketingMapper(),
                eventPublisher,
                storeServiceClient
        );
    }

    @Test
    void createCampaignValidatesStoreAndEnqueuesCreatedAndScheduledEvents() {
        when(securityUtils.getCurrentUserEmail()).thenReturn("seller@esprit.tn");
        when(campaignRepository.save(any(MarketingCampaign.class))).thenAnswer(inv -> inv.getArgument(0));

        CampaignRequest request = new CampaignRequest();
        request.setStoreId(5L);
        request.setName("Lancement Ete");
        request.setChannel("instagram");
        request.setGoal("Ventes +30%");
        request.setBudget(new BigDecimal("450.00"));
        request.setStartDate(LocalDate.now());
        request.setEndDate(LocalDate.now().plusDays(14));
        request.setStatus(CampaignStatus.ACTIVE);

        CampaignResponse response = campaignService.createCampaign(request);

        assertEquals("INSTAGRAM", response.getChannel());
        assertEquals("Ventes +30%", response.getObjective());
        assertEquals(CampaignStatus.ACTIVE, response.getStatus());
        verify(storeServiceClient).validateStoreExistsIfEnabled(5L);
        verify(eventPublisher).enqueueCampaignCreated(any(MarketingCampaign.class));
        verify(eventPublisher).enqueueCampaignScheduled(any(MarketingCampaign.class));
        verify(eventPublisher, never()).enqueueCampaignPublished(any());
    }

    @Test
    void patchCampaignRejectsInvalidDateRangeAndTerminalStatusTransition() {
        MarketingCampaign completed = new MarketingCampaign();
        completed.createCampaign(1L, "seller@esprit.tn", "Promo", "FACEBOOK", "Goal",
                new BigDecimal("100.00"), LocalDate.now(), LocalDate.now().plusDays(5), CampaignStatus.COMPLETED);

        when(campaignRepository.findById(42L)).thenReturn(Optional.of(completed));

        CampaignPatchRequest patchStatus = new CampaignPatchRequest();
        patchStatus.setStatus(CampaignStatus.ACTIVE);
        assertThrows(BusinessConflictException.class, () -> campaignService.patchCampaign(42L, patchStatus));

        CampaignRequest badDates = new CampaignRequest();
        badDates.setName("Bad Dates");
        badDates.setStartDate(LocalDate.now().plusDays(10));
        badDates.setEndDate(LocalDate.now().plusDays(2));
        assertThrows(BadRequestException.class, () -> campaignService.createCampaign(badDates));
    }

    @Test
    void deleteCampaignBlocksWhenPublicationsExist() {
        MarketingCampaign campaign = new MarketingCampaign();
        campaign.createCampaign(1L, "seller@esprit.tn", "Promo", "TIKTOK", "Goal",
                BigDecimal.TEN, null, null, CampaignStatus.DRAFT);

        when(campaignRepository.findById(9L)).thenReturn(Optional.of(campaign));
        when(publicationRepository.countByCampaignId(9L)).thenReturn(2L);

        assertThrows(BusinessConflictException.class, () -> campaignService.deleteCampaign(9L));
        verify(campaignRepository, never()).delete(any(MarketingCampaign.class));
    }
}
