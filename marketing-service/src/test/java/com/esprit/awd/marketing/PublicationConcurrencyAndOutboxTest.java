package com.esprit.awd.marketing;

import com.esprit.awd.marketing.entity.*;
import com.esprit.awd.marketing.event.MarketingEventPublisher;
import com.esprit.awd.marketing.exception.BusinessConflictException;
import com.esprit.awd.marketing.repository.*;
import com.esprit.awd.marketing.service.ScheduledPublicationService;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:pubconcurrencydb;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "eureka.client.enabled=false",
        "marketing.seed.enabled=false",
        "marketing.scheduler.enabled=false",
        "marketing.outbox.max-attempts=3",
        "marketing.outbox.base-backoff-seconds=5",
        "marketing.outbox.stale-processing-seconds=60",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "management.health.rabbit.enabled=false",
        "marketing.integrations.local-simulation-enabled=true",
        "jwt.secret=test-only-hmac-sha256-secret-key-for-concurrency-and-outbox-tests-2026",
        "jwt.require-configured-secret=true"
})
class PublicationConcurrencyAndOutboxTest {

    enum StubMode { ACK, NACK, THROW_AMQP }

    @TestConfiguration
    static class StubRabbitConfig {
        @Bean
        @Primary
        ConfigurableStubRabbitTemplate stubRabbitTemplate(ConnectionFactory connectionFactory) {
            return new ConfigurableStubRabbitTemplate(connectionFactory);
        }
    }

    static class ConfigurableStubRabbitTemplate extends RabbitTemplate {
        volatile StubMode mode = StubMode.ACK;
        final List<String> sentEventTypes = new ArrayList<>();
        final AtomicInteger sendAttempts = new AtomicInteger();

        ConfigurableStubRabbitTemplate(ConnectionFactory connectionFactory) {
            super(connectionFactory);
        }

        @Override
        public void convertAndSend(String exchange, String routingKey, Object object, CorrelationData correlationData) throws AmqpException {
            sendAttempts.incrementAndGet();
            if (mode == StubMode.THROW_AMQP) {
                throw new AmqpException("Broker unreachable simulated");
            }
            if (mode == StubMode.NACK) {
                if (correlationData != null) {
                    correlationData.getFuture().complete(new CorrelationData.Confirm(false, "broker NACK"));
                }
                return;
            }
            sentEventTypes.add(String.valueOf(object));
            if (correlationData != null) {
                correlationData.getFuture().complete(new CorrelationData.Confirm(true, null));
            }
        }

        void reset(StubMode nextMode) {
            this.mode = nextMode;
            this.sentEventTypes.clear();
            this.sendAttempts.set(0);
        }
    }

    @Autowired
    private MockMvc mockMvc;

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

    @Autowired
    private ScheduledPublicationService publicationService;

    @Autowired
    private MarketingEventPublisher eventPublisher;

    @Autowired
    private ConfigurableStubRabbitTemplate rabbitTemplate;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @BeforeEach
    void cleanDb() {
        rabbitTemplate.reset(StubMode.ACK);
        outboxEventRepository.deleteAll();
        publicationRepository.deleteAll();
        contentRepository.deleteAll();
        socialAccountRepository.deleteAll();
        campaignRepository.deleteAll();
        SecurityContextHolder.clearContext();
    }

    @Test
    void concurrentManualPublishAllowsExactlyOneSuccessAndBlocksDuplicate() throws Exception {
        MarketingCampaign campaign = saveCampaign("seller@esprit.tn", com.esprit.awd.marketing.entity.CampaignStatus.ACTIVE);
        MarketingContent content = saveContent(campaign, "Post Concurrency");
        SocialAccount account = saveAccount("seller@esprit.tn", SocialPlatform.INSTAGRAM, "ConcurrencyPage");
        ScheduledPublication post = savePublication(campaign, content, account, LocalDateTime.now().plusDays(1));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<Boolean> task = () -> {
            SecurityContext ctx = SecurityContextHolder.createEmptyContext();
            ctx.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    "seller@esprit.tn", "n/a", List.of(new SimpleGrantedAuthority("ROLE_SELLER"))));
            SecurityContextHolder.setContext(ctx);
            ready.countDown();
            assertTrue(start.await(5, TimeUnit.SECONDS));
            try {
                publicationService.publishPublication(post.getId());
                return true;
            } catch (BusinessConflictException expectedDuplicate) {
                return false;
            } finally {
                SecurityContextHolder.clearContext();
            }
        };

        try {
            Future<Boolean> f1 = pool.submit(task);
            Future<Boolean> f2 = pool.submit(task);
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            int successes = (f1.get(10, TimeUnit.SECONDS) ? 1 : 0) + (f2.get(10, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successes);
        } finally {
            pool.shutdownNow();
        }

        ScheduledPublication reloaded = publicationRepository.findById(post.getId()).orElseThrow();
        assertEquals(PublicationStatus.PUBLISHED, reloaded.getStatus());
        assertEquals(1, outboxEventRepository.findAll().stream()
                .filter(e -> "PostPublished".equals(e.getEventType()))
                .count());
    }

    @Test
    void schedulerSkipsPausedCampaignsCancelsCancelledAndFailsCompleted() {
        MarketingCampaign paused = saveCampaign("s1@esprit.tn", com.esprit.awd.marketing.entity.CampaignStatus.PAUSED);
        MarketingCampaign cancelled = saveCampaign("s1@esprit.tn", com.esprit.awd.marketing.entity.CampaignStatus.CANCELLED);
        MarketingCampaign completed = saveCampaign("s1@esprit.tn", com.esprit.awd.marketing.entity.CampaignStatus.COMPLETED);
        SocialAccount account = saveAccount("s1@esprit.tn", SocialPlatform.FACEBOOK, "SchedulerGuardPage");

        ScheduledPublication pausedPost = savePublication(paused, saveContent(paused, "Paused"), account, LocalDateTime.now().minusMinutes(5));
        ScheduledPublication cancelledPost = savePublication(cancelled, saveContent(cancelled, "Cancelled"), account, LocalDateTime.now().minusMinutes(5));
        ScheduledPublication completedPost = savePublication(completed, saveContent(completed, "Completed"), account, LocalDateTime.now().minusMinutes(5));

        int published = publicationService.publishDueScheduledPublications();
        assertEquals(0, published);

        assertEquals(PublicationStatus.SCHEDULED, publicationRepository.findById(pausedPost.getId()).orElseThrow().getStatus());
        assertEquals(PublicationStatus.CANCELLED, publicationRepository.findById(cancelledPost.getId()).orElseThrow().getStatus());
        assertEquals(PublicationStatus.FAILED, publicationRepository.findById(completedPost.getId()).orElseThrow().getStatus());
    }

    @Test
    void adminCannotLinkAnotherSellersSocialAccountToCampaign() throws Exception {
        MarketingCampaign sellerACampaign = saveCampaign("sellera@esprit.tn", com.esprit.awd.marketing.entity.CampaignStatus.ACTIVE);
        MarketingContent sellerAContent = saveContent(sellerACampaign, "Contenu A");
        SocialAccount sellerBAccount = saveAccount("sellerb@esprit.tn", SocialPlatform.INSTAGRAM, "SellerBPage");

        String adminToken = generateJwt("admin@esprit.tn", List.of("ROLE_ADMIN"));

        mockMvc.perform(post("/api/v1/publications")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "campaignId": %d,
                                  "contentId": %d,
                                  "socialAccountId": %d,
                                  "scheduledDate": "%s"
                                }
                                """.formatted(
                                        sellerACampaign.getId(),
                                        sellerAContent.getId(),
                                        sellerBAccount.getId(),
                                        LocalDateTime.now().plusDays(2).withNano(0))))
                .andExpect(status().isConflict());
    }

    @Test
    void outboxEnforcesBackoffMaxAttemptsFailedAndRecoversStaleProcessingAfterAck() {
        rabbitTemplate.reset(StubMode.NACK);

        OutboxEvent event = new OutboxEvent();
        event.setEventId("outbox-test-1");
        event.setEventType("PostPublished");
        event.setExchangeName("tijara.events");
        event.setRoutingKey("marketing.post.published");
        event.setOccurredAt(Instant.now());
        event.setPayloadJson("{\"postId\":42}");
        event.setStatus(OutboxStatus.PENDING);
        event = outboxEventRepository.save(event);

        // First flush receives NACK -> stays PENDING with attemptCount=1 and future nextAttemptAt
        eventPublisher.flushPendingOutboxEvents();
        OutboxEvent afterFirstNack = outboxEventRepository.findById(event.getId()).orElseThrow();
        assertEquals(OutboxStatus.PENDING, afterFirstNack.getStatus());
        assertEquals(1, afterFirstNack.getAttemptCount());
        assertNull(afterFirstNack.getLockedAt());
        assertNotNull(afterFirstNack.getNextAttemptAt());
        assertTrue(afterFirstNack.getNextAttemptAt().isAfter(LocalDateTime.now()));
        assertTrue(afterFirstNack.getLastError().contains("NACK"));

        // Immediate flush must respect backoff and skip the event
        int attemptsBeforeImmediateFlush = rabbitTemplate.sendAttempts.get();
        eventPublisher.flushPendingOutboxEvents();
        assertEquals(attemptsBeforeImmediateFlush, rabbitTemplate.sendAttempts.get());

        // Simulate reaching maxAttempts=3 under persistent AMQP failure -> FAILED
        rabbitTemplate.mode = StubMode.THROW_AMQP;
        afterFirstNack.setAttemptCount(2);
        afterFirstNack.setNextAttemptAt(LocalDateTime.now().minusSeconds(1));
        outboxEventRepository.save(afterFirstNack);

        eventPublisher.flushPendingOutboxEvents();
        OutboxEvent permanentlyFailed = outboxEventRepository.findById(event.getId()).orElseThrow();
        assertEquals(OutboxStatus.FAILED, permanentlyFailed.getStatus());
        assertEquals(3, permanentlyFailed.getAttemptCount());

        // Stale PROCESSING row (e.g. crashed pod) is recovered and delivered when RabbitMQ ACKs again
        OutboxEvent crashed = new OutboxEvent();
        crashed.setEventId("outbox-crash-2");
        crashed.setEventType("MarketingCampaignCreated");
        crashed.setExchangeName("tijara.events");
        crashed.setRoutingKey("marketing.campaign.created");
        crashed.setOccurredAt(Instant.now());
        crashed.setPayloadJson("{\"campaignId\":99}");
        crashed.setStatus(OutboxStatus.PROCESSING);
        crashed.setLockedAt(LocalDateTime.now().minusMinutes(10));
        crashed.setNextAttemptAt(LocalDateTime.now().minusMinutes(10));
        crashed = outboxEventRepository.save(crashed);

        rabbitTemplate.reset(StubMode.ACK);
        eventPublisher.flushPendingOutboxEvents();

        OutboxEvent recovered = outboxEventRepository.findById(crashed.getId()).orElseThrow();
        assertEquals(OutboxStatus.SENT, recovered.getStatus());
        assertNull(recovered.getLockedAt());
        assertNotNull(recovered.getSentAt());
        assertEquals(1, rabbitTemplate.sentEventTypes.size());
    }

    private MarketingCampaign saveCampaign(String ownerEmail, com.esprit.awd.marketing.entity.CampaignStatus status) {
        MarketingCampaign campaign = new MarketingCampaign();
        campaign.createCampaign(1L, ownerEmail, "Campaign " + status, "INSTAGRAM",
                "Test Goal", new BigDecimal("100.00"), null, null, status);
        return campaignRepository.save(campaign);
    }

    private MarketingContent saveContent(MarketingCampaign campaign, String title) {
        MarketingContent content = new MarketingContent();
        content.createContent(campaign, title, "Description " + title, null, ContentType.POST);
        return contentRepository.save(content);
    }

    private SocialAccount saveAccount(String ownerEmail, SocialPlatform platform, String name) {
        SocialAccount account = new SocialAccount();
        account.setOwnerEmail(ownerEmail);
        account.setPlatform(platform);
        account.setAccountName(name);
        account.connectAccount();
        return socialAccountRepository.save(account);
    }

    private ScheduledPublication savePublication(MarketingCampaign campaign,
                                                 MarketingContent content,
                                                 SocialAccount account,
                                                 LocalDateTime scheduledDate) {
        ScheduledPublication pub = new ScheduledPublication();
        pub.setCampaign(campaign);
        pub.setContent(content);
        pub.setSocialAccount(account);
        pub.schedulePublication(scheduledDate);
        return publicationRepository.save(pub);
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
}
