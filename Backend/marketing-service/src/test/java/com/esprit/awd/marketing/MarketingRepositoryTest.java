package com.esprit.awd.marketing;

import com.esprit.awd.marketing.entity.*;
import com.esprit.awd.marketing.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:marketingrepotest;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "eureka.client.enabled=false"
})
class MarketingRepositoryTest {

    @Autowired
    private MarketingCampaignRepository campaignRepository;

    @Autowired
    private MarketingContentRepository contentRepository;

    @Autowired
    private SocialAccountRepository socialAccountRepository;

    @Autowired
    private ScheduledPublicationRepository publicationRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Test
    void flywaySchemaMatchesEntitiesAndQueriesWorkCorrectly() {
        MarketingCampaign active = new MarketingCampaign();
        active.createCampaign(12L, "repo@esprit.tn", "Promo Automne", "INSTAGRAM", "Notoriete",
                new BigDecimal("350.00"), null, null, CampaignStatus.ACTIVE);
        campaignRepository.save(active);

        MarketingCampaign completed = new MarketingCampaign();
        completed.createCampaign(12L, "repo@esprit.tn", "Promo Ete", "FACEBOOK", "Conversion",
                new BigDecimal("200.00"), null, null, CampaignStatus.COMPLETED);
        campaignRepository.save(completed);

        List<MarketingCampaign> impacted = campaignRepository.findByStoreIdAndStatusIn(
                12L, List.of(CampaignStatus.DRAFT, CampaignStatus.ACTIVE));
        assertEquals(1, impacted.size());
        assertEquals("Promo Automne", impacted.get(0).getName());

        MarketingContent content = new MarketingContent();
        content.createContent(active, "Post Automne", "Description", "https://cdn.example.com/a.jpg", ContentType.IMAGE);
        contentRepository.save(content);

        SocialAccount account = new SocialAccount();
        account.setStoreId(12L);
        account.setOwnerEmail("repo@esprit.tn");
        account.setPlatform(SocialPlatform.INSTAGRAM);
        account.setAccountName("BoutiqueRepo");
        account.connectAccount();
        socialAccountRepository.save(account);

        ScheduledPublication post = new ScheduledPublication();
        post.setCampaign(active);
        post.setContent(content);
        post.setSocialAccount(account);
        post.schedulePublication(LocalDateTime.now().plusDays(1));
        publicationRepository.save(post);

        assertEquals(1, publicationRepository.countByCampaignId(active.getId()));
        assertFalse(contentRepository.findByCampaignIdOrderByCreatedAtDesc(active.getId()).isEmpty());

        OutboxEvent outbox = new OutboxEvent();
        outbox.setEventId("evt-repo-1");
        outbox.setEventType("MarketingCampaignCreated");
        outbox.setExchangeName("tijara.events");
        outbox.setRoutingKey("marketing.campaign.created");
        outbox.setOccurredAt(Instant.now());
        outbox.setPayloadJson("{\"campaignId\":1}");
        outbox.setStatus(OutboxStatus.PENDING);
        outboxEventRepository.save(outbox);

        assertEquals(1, outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING).size());
    }
}
