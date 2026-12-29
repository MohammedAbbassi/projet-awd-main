package com.esprit.awd.marketing;

import com.esprit.awd.marketing.entity.*;
import com.esprit.awd.marketing.event.DomainEventEnvelope;
import com.esprit.awd.marketing.repository.*;
import com.esprit.awd.marketing.service.ScheduledPublicationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:marketingtestdb;DB_CLOSE_DELAY=-1",
        "eureka.client.enabled=false",
        "marketing.seed.enabled=false",
        "marketing.scheduler.enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "management.health.rabbit.enabled=false",
        "marketing.integrations.local-simulation-enabled=true",
        "jwt.secret=test-only-hmac-sha256-secret-key-for-tijara360-integration-tests-2026",
        "jwt.require-configured-secret=true"
})
class MarketingServiceIntegrationTest {

    @TestConfiguration
    static class TestRabbitConfig {
        @Bean
        @Primary
        RecordingRabbitTemplate recordingRabbitTemplate(ConnectionFactory connectionFactory) {
            return new RecordingRabbitTemplate(connectionFactory);
        }
    }

    static class RecordingRabbitTemplate extends RabbitTemplate {
        record PublishedRecord(String exchange, String routingKey, Object message) {}
        final List<PublishedRecord> sentEvents = new ArrayList<>();

        RecordingRabbitTemplate(ConnectionFactory connectionFactory) {
            super(connectionFactory);
        }

        @Override
        public void convertAndSend(String exchange, String routingKey, Object object) throws AmqpException {
            sentEvents.add(new PublishedRecord(exchange, routingKey, object));
        }

        @Override
        public void convertAndSend(String exchange, String routingKey, Object object, CorrelationData correlationData) throws AmqpException {
            sentEvents.add(new PublishedRecord(exchange, routingKey, object));
            if (correlationData != null) {
                correlationData.getFuture().complete(new CorrelationData.Confirm(true, null));
            }
        }

        void clear() {
            sentEvents.clear();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MarketingCampaignRepository campaignRepository;

    @Autowired
    private MarketingContentRepository contentRepository;

    @Autowired
    private SocialAccountRepository socialAccountRepository;

    @Autowired
    private ScheduledPublicationRepository publicationRepository;

    @Autowired
    private PerformanceMetricRepository metricRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private ScheduledPublicationService publicationService;

    @Autowired
    private RecordingRabbitTemplate rabbitTemplate;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private String sellerToken;
    private String otherSellerToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        rabbitTemplate.clear();
        outboxEventRepository.deleteAll();
        metricRepository.deleteAll();
        publicationRepository.deleteAll();
        contentRepository.deleteAll();
        socialAccountRepository.deleteAll();
        campaignRepository.deleteAll();

        sellerToken = generateJwt("seller@esprit.tn", List.of("ROLE_SELLER"));
        otherSellerToken = generateJwt("other@esprit.tn", List.of("ROLE_SELLER"));
        adminToken = generateJwt("admin@esprit.tn", List.of("ROLE_ADMIN"));
    }

    private String generateJwt(String email, List<String> roles) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(email)
                .claim("roles", roles)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(key)
                .compact();
    }

    @Test
    void shouldReturn401WhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/campaigns"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void shouldAcceptBearerTokenWithExtraWhitespace() throws Exception {
        mockMvc.perform(get("/api/v1/campaigns")
                        .header("Authorization", "Bearer   " + sellerToken + " "))
                .andExpect(status().isOk());
    }

    @Test
    void shouldCreateListUpdateStatusPatchAndDeleteCampaign() throws Exception {
        String createPayload = """
                {
                  "storeId": 10,
                  "name": "Campagne Printemps 2026",
                  "channel": "INSTAGRAM",
                  "goal": "Generer 500 ventes",
                  "budget": 1200.50,
                  "status": "DRAFT"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.campaignId").isNumber())
                .andExpect(jsonPath("$.storeId").value(10))
                .andExpect(jsonPath("$.name").value("Campagne Printemps 2026"))
                .andExpect(jsonPath("$.objective").value("Generer 500 ventes"))
                .andExpect(jsonPath("$.budget").value(1200.5))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long campaignId = created.get("id").asLong();

        mockMvc.perform(patch("/api/v1/campaigns/" + campaignId + "/status")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"ACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(get("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + sellerToken)
                        .param("status", "ACTIVE")
                        .param("storeId", "10")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(campaignId));

        mockMvc.perform(patch("/api/v1/campaigns/" + campaignId + "/status")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Terminal state transition rejected with 409 Conflict
        mockMvc.perform(patch("/api/v1/campaigns/" + campaignId + "/status")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"ACTIVE\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectInvalidBudgetDateRangeMediaUrlAndPastSchedule() throws Exception {
        mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Negative Budget", "channel": "TIKTOK", "budget": -100.0}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Campagne Invalide",
                                  "channel": "TIKTOK",
                                  "startDate": "2026-12-20",
                                  "endDate": "2026-12-10"
                                }
                                """))
                .andExpect(status().isBadRequest());

        MvcResult campRes = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Campagne Valide", "channel": "INSTAGRAM"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long campaignId = objectMapper.readTree(campRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/contents")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Contenu Invalide", "mediaUrl": "ftp://invalid-url"}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/posts")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "content": "Post dans le passe",
                                  "platform": "INSTAGRAM",
                                  "publishAt": "2020-01-01T10:00:00"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldEnforceOwnershipForOtherSellersAndAllowAdmin() throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Campagne Privee", "channel": "FACEBOOK", "goal": "Notoriete"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long campaignId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + otherSellerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Campagne Privee"));
    }

    @Test
    void shouldSchedulePublishViaPostEmitOutboxEventTrackMetricsAndEnforceDeletionGuards() throws Exception {
        MvcResult campRes = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"storeId": 3, "name": "Lancement Sneakers", "channel": "INSTAGRAM", "goal": "Engagement"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long campaignId = objectMapper.readTree(campRes.getResponse().getContentAsString()).get("id").asLong();

        String futureDate = LocalDateTime.now().plusDays(5).withNano(0).toString();
        MvcResult postRes = mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/posts")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "content": "Decouvrez nos nouvelles sneakers en edition limitee !",
                                  "platform": "INSTAGRAM",
                                  "publishAt": "%s"
                                }
                                """.formatted(futureDate)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.postId").isNumber())
                .andExpect(jsonPath("$.platform").value("INSTAGRAM"))
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andReturn();
        JsonNode postNode = objectMapper.readTree(postRes.getResponse().getContentAsString());
        long postId = postNode.get("postId").asLong();
        long contentId = postNode.get("contentId").asLong();

        // Deletion policy: cannot delete campaign or content referenced by publications
        mockMvc.perform(delete("/api/v1/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/v1/contents/" + contentId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isConflict());

        // Publish using POST /api/v1/publications/{id}/publish
        mockMvc.perform(post("/api/v1/publications/" + postId + "/publish")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.publishedAt").isNotEmpty())
                .andExpect(jsonPath("$.externalPostId").isNotEmpty());

        // Prevent duplicate publishing and cancelling already-published post
        mockMvc.perform(post("/api/v1/publications/" + postId + "/publish")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isConflict());
        mockMvc.perform(patch("/api/v1/publications/" + postId + "/cancel")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isConflict());

        List<RecordingRabbitTemplate.PublishedRecord> postPublishedEvents = rabbitTemplate.sentEvents.stream()
                .filter(e -> "tijara.events".equals(e.exchange()) && "marketing.post.published".equals(e.routingKey()))
                .toList();
        assertEquals(1, postPublishedEvents.size());
        DomainEventEnvelope emitted = (DomainEventEnvelope) postPublishedEvents.get(0).message();
        assertEquals("PostPublished", emitted.getType());
        assertNotNull(emitted.getEventId());
        assertNotNull(emitted.getOccurredAt());
        assertEquals(postId, ((Number) emitted.getPayload().get("postId")).longValue());
        assertEquals("INSTAGRAM", emitted.getPayload().get("platform"));
        assertTrue(outboxEventRepository.existsByEventIdAndStatus(emitted.getEventId(), OutboxStatus.SENT));

        // Negative metric rejection via API (400)
        mockMvc.perform(post("/api/v1/publications/" + postId + "/metrics")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reach": -10, "likes": 5, "comments": 1, "shares": 1}
                                """))
                .andExpect(status().isBadRequest());

        // Valid metric recording & calculation
        mockMvc.perform(post("/api/v1/publications/" + postId + "/metrics")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reach": 1000, "likes": 120, "comments": 20, "shares": 10}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.engagementRate").value(15.0))
                .andExpect(jsonPath("$.dataSource").value("MANUAL_ENTRY"));

        mockMvc.perform(get("/api/v1/campaigns/" + campaignId + "/performance")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPublications").value(1))
                .andExpect(jsonPath("$.publishedCount").value(1))
                .andExpect(jsonPath("$.totalReach").value(1000))
                .andExpect(jsonPath("$.overallEngagementRate").value(15.0));

        mockMvc.perform(get("/api/v1/performance/overview")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCampaigns").value(1))
                .andExpect(jsonPath("$.publishedPublications").value(1))
                .andExpect(jsonPath("$.topPublications", hasSize(1)));

        // Delete post first, then content & campaign succeed
        mockMvc.perform(delete("/api/v1/posts/" + postId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/v1/contents/" + contentId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/v1/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldManageUpdateDuplicateAndDisconnectSocialAccounts() throws Exception {
        MvcResult accRes = mockMvc.perform(post("/api/v1/social-accounts")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"platform": "TIKTOK", "accountName": "MaBoutiqueTT", "accountHandle": "@maboutique"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.connected").value(true))
                .andReturn();
        long accountId = objectMapper.readTree(accRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate account rejected with 409 Conflict
        mockMvc.perform(post("/api/v1/social-accounts")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"platform": "TIKTOK", "accountName": "MaBoutiqueTT", "accountHandle": "@maboutique"}
                                """))
                .andExpect(status().isConflict());

        // Invalid platform value rejected with 400 Bad Request
        mockMvc.perform(post("/api/v1/social-accounts")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"platform": "INVALID_SOCIAL", "accountName": "Test"}
                                """))
                .andExpect(status().isBadRequest());

        // Update account info
        mockMvc.perform(put("/api/v1/social-accounts/" + accountId)
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"platform": "TIKTOK", "accountName": "MaBoutiqueTT Pro", "accountHandle": "@maboutiquepro"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountName").value("MaBoutiqueTT Pro"));

        mockMvc.perform(patch("/api/v1/social-accounts/" + accountId + "/disconnect")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.connected").value(false));

        MvcResult campRes = mockMvc.perform(post("/api/v1/campaigns")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Campagne TikTok", "channel": "TIKTOK"}
                                """))
                .andReturn();
        long campaignId = objectMapper.readTree(campRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult contentRes = mockMvc.perform(post("/api/v1/campaigns/" + campaignId + "/contents")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Video Demo", "description": "Demonstration produit", "contentType": "VIDEO"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long contentId = objectMapper.readTree(contentRes.getResponse().getContentAsString()).get("id").asLong();

        // Scheduling onto disconnected account rejected with 409 Conflict
        mockMvc.perform(post("/api/v1/publications")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "campaignId": %d,
                                  "contentId": %d,
                                  "socialAccountId": %d,
                                  "scheduledDate": "%s"
                                }
                                """.formatted(campaignId, contentId, accountId, LocalDateTime.now().plusDays(4).withNano(0))))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldAutoPublishDueScheduledPublicationsAndEmitPostPublished() {
        MarketingCampaign campaign = new MarketingCampaign();
        campaign.createCampaign(1L, "seller@esprit.tn", "Auto Scheduler Campaign", "FACEBOOK",
                "Conversion", new BigDecimal("500.00"), null, null, CampaignStatus.ACTIVE);
        campaign = campaignRepository.save(campaign);

        MarketingContent content = new MarketingContent();
        content.createContent(campaign, "Scheduled Post", "Contenu auto publie", null, ContentType.POST);
        content = contentRepository.save(content);

        SocialAccount account = new SocialAccount();
        account.setOwnerEmail("seller@esprit.tn");
        account.setPlatform(SocialPlatform.FACEBOOK);
        account.setAccountName("Page Test");
        account.connectAccount();
        account = socialAccountRepository.save(account);

        ScheduledPublication duePost = new ScheduledPublication();
        duePost.setCampaign(campaign);
        duePost.setContent(content);
        duePost.setSocialAccount(account);
        duePost.schedulePublication(LocalDateTime.now().minusMinutes(5));
        duePost = publicationRepository.save(duePost);

        int published = publicationService.publishDueScheduledPublications();
        assertEquals(1, published);

        ScheduledPublication reloaded = publicationRepository.findById(duePost.getId()).orElseThrow();
        assertEquals(PublicationStatus.PUBLISHED, reloaded.getStatus());
        assertNotNull(reloaded.getPublishedAt());
        assertEquals(1, rabbitTemplate.sentEvents.stream()
                .filter(e -> "tijara.events".equals(e.exchange())
                        && "marketing.post.published".equals(e.routingKey())
                        && e.message() instanceof DomainEventEnvelope env
                        && "PostPublished".equals(env.getType()))
                .count());
    }
}
