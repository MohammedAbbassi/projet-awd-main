package com.esprit.awd.marketing;

import com.esprit.awd.marketing.entity.CampaignStatus;
import com.esprit.awd.marketing.entity.MarketingCampaign;
import com.esprit.awd.marketing.event.DomainEventEnvelope;
import com.esprit.awd.marketing.event.MarketingDomainEventListener;
import com.esprit.awd.marketing.repository.MarketingCampaignRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarketingDomainEventListenerTest {

    @Mock
    private MarketingCampaignRepository campaignRepository;

    @InjectMocks
    private MarketingDomainEventListener listener;

    @Test
    void storeDeletedEventPausesDraftAndActiveCampaignsForStore() {
        MarketingCampaign active = new MarketingCampaign();
        active.createCampaign(7L, "seller@esprit.tn", "Active", "INSTAGRAM", null,
                BigDecimal.TEN, null, null, CampaignStatus.ACTIVE);
        MarketingCampaign draft = new MarketingCampaign();
        draft.createCampaign(7L, "seller@esprit.tn", "Draft", "TIKTOK", null,
                BigDecimal.ZERO, null, null, CampaignStatus.DRAFT);

        when(campaignRepository.findByStoreIdAndStatusIn(7L, List.of(CampaignStatus.DRAFT, CampaignStatus.ACTIVE)))
                .thenReturn(List.of(active, draft));

        DomainEventEnvelope envelope = new DomainEventEnvelope("StoreDeleted", Map.of("storeId", 7));
        listener.onDomainEvent(envelope);

        assertEquals(CampaignStatus.PAUSED, active.getStatus());
        assertEquals(CampaignStatus.PAUSED, draft.getStatus());
        verify(campaignRepository).saveAll(List.of(active, draft));
    }

    @Test
    void invalidStoreDeletedPayloadThrowsForDeadLetterRouting() {
        DomainEventEnvelope badEnvelope = new DomainEventEnvelope("StoreDeleted", Map.of("storeId", "invalid"));
        assertThrows(IllegalArgumentException.class, () -> listener.onDomainEvent(badEnvelope));
    }
}
