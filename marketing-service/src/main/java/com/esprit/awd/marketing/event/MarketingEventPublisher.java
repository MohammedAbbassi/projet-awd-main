package com.esprit.awd.marketing.event;

import com.esprit.awd.marketing.entity.MarketingCampaign;
import com.esprit.awd.marketing.entity.OutboxEvent;
import com.esprit.awd.marketing.entity.OutboxStatus;
import com.esprit.awd.marketing.entity.ScheduledPublication;
import com.esprit.awd.marketing.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Publisher d'evenements metier utilisant un Outbox transactionnel :
 * les evenements (dont PostPublished) sont persistes dans la meme transaction metier
 * puis diffuses sur RabbitMQ uniquement apres commit reussi.
 */
@Component
public class MarketingEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(MarketingEventPublisher.class);
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final RabbitTemplate rabbitTemplate;
    private final OutboxEventRepository outboxRepository;
    private final OutboxDispatchExecutor dispatchExecutor;
    private final ApplicationEventPublisher springEventPublisher;
    private final ObjectMapper objectMapper;

    @Value("${marketing.events.exchange:tijara.events}")
    private String exchange;

    @Value("${marketing.events.routing-keys.campaign-created:marketing.campaign.created}")
    private String campaignCreatedRoutingKey;

    @Value("${marketing.events.routing-keys.post-published:marketing.post.published}")
    private String postPublishedRoutingKey;

    @Value("${marketing.events.routing-keys.campaign-scheduled:marketing.campaign.scheduled}")
    private String campaignScheduledRoutingKey;

    @Value("${marketing.events.routing-keys.campaign-published:marketing.campaign.published}")
    private String campaignPublishedRoutingKey;

    @Value("${marketing.events.rabbitmq-enabled:true}")
    private boolean rabbitmqEnabled;

    @Value("${marketing.outbox.confirm-enabled:true}")
    private boolean publisherConfirmEnabled;

    @Value("${marketing.outbox.confirm-timeout-ms:5000}")
    private long publisherConfirmTimeoutMs;

    @Value("${marketing.outbox.stale-processing-seconds:120}")
    private long staleProcessingSeconds;

    public MarketingEventPublisher(RabbitTemplate rabbitTemplate,
                                   OutboxEventRepository outboxRepository,
                                   OutboxDispatchExecutor dispatchExecutor,
                                   ApplicationEventPublisher springEventPublisher,
                                   ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.outboxRepository = outboxRepository;
        this.dispatchExecutor = dispatchExecutor;
        this.springEventPublisher = springEventPublisher;
        this.objectMapper = objectMapper;
    }

    public void enqueuePostPublished(ScheduledPublication publication) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("postId", publication.getId());
        payload.put("platform", publication.getSocialAccount().getPlatform().name());
        payload.put("campaignId", publication.getCampaign().getId());
        if (publication.getCampaign().getStoreId() != null) {
            payload.put("storeId", publication.getCampaign().getStoreId());
        }
        payload.put("accountName", publication.getSocialAccount().getAccountName());
        payload.put("ownerEmail", publication.getCampaign().getOwnerEmail());
        payload.put("publishedAt", publication.getPublishedAt() != null ? publication.getPublishedAt().toString() : null);

        enqueueEvent(postPublishedRoutingKey, "PostPublished", payload);
    }

    public void enqueueCampaignCreated(MarketingCampaign campaign) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("campaignId", campaign.getId());
        if (campaign.getStoreId() != null) {
            payload.put("storeId", campaign.getStoreId());
        }
        payload.put("name", campaign.getName());
        payload.put("channel", campaign.getChannel());
        payload.put("budget", campaign.getBudget());
        payload.put("status", campaign.getStatus().name());
        payload.put("ownerEmail", campaign.getOwnerEmail());

        enqueueEvent(campaignCreatedRoutingKey, "MarketingCampaignCreated", payload);
    }

    public void enqueueCampaignScheduled(MarketingCampaign campaign) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("campaignId", campaign.getId());
        if (campaign.getStoreId() != null) {
            payload.put("storeId", campaign.getStoreId());
        }
        payload.put("name", campaign.getName());
        payload.put("channel", campaign.getChannel());
        payload.put("status", campaign.getStatus().name());
        payload.put("ownerEmail", campaign.getOwnerEmail());

        enqueueEvent(campaignScheduledRoutingKey, "CampaignScheduled", payload);
    }

    public void enqueueCampaignPublished(MarketingCampaign campaign) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("campaignId", campaign.getId());
        if (campaign.getStoreId() != null) {
            payload.put("storeId", campaign.getStoreId());
        }
        payload.put("name", campaign.getName());
        payload.put("status", campaign.getStatus().name());
        payload.put("ownerEmail", campaign.getOwnerEmail());

        enqueueEvent(campaignPublishedRoutingKey, "CampaignPublished", payload);
    }

    private void enqueueEvent(String routingKey, String eventType, Map<String, Object> payload) {
        try {
            OutboxEvent outbox = new OutboxEvent();
            outbox.setEventId(UUID.randomUUID().toString());
            outbox.setEventType(eventType);
            outbox.setExchangeName(exchange);
            outbox.setRoutingKey(routingKey);
            outbox.setOccurredAt(Instant.now());
            outbox.setPayloadJson(objectMapper.writeValueAsString(payload));
            outbox.setStatus(OutboxStatus.PENDING);

            OutboxEvent saved = outboxRepository.save(outbox);
            springEventPublisher.publishEvent(new OutboxCreatedEvent(saved.getId()));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Impossible de serialiser l'evenement " + eventType, ex);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOutboxCreated(OutboxCreatedEvent event) {
        if (!rabbitmqEnabled) {
            return;
        }
        dispatchById(event.outboxId());
    }

    @Scheduled(fixedDelayString = "${marketing.outbox.fixed-delay-ms:30000}")
    public void flushPendingOutboxEvents() {
        if (!rabbitmqEnabled) {
            return;
        }
        int recovered = dispatchExecutor.recoverStaleProcessing(LocalDateTime.now().minusSeconds(staleProcessingSeconds));
        if (recovered > 0) {
            log.warn("Outbox RabbitMQ : {} evenement(s) bloques en PROCESSING remis en PENDING", recovered);
        }
        List<Long> pendingIds = outboxRepository.findClaimablePendingIds(
                OutboxStatus.PENDING, LocalDateTime.now(), PageRequest.of(0, 50));
        for (Long id : pendingIds) {
            dispatchById(id);
        }
    }

    private void dispatchById(Long outboxId) {
        OutboxEvent claimed = dispatchExecutor.claimForProcessing(outboxId);
        if (claimed == null) {
            return;
        }
        try {
            Map<String, Object> payload = objectMapper.readValue(claimed.getPayloadJson(), MAP_TYPE);
            DomainEventEnvelope envelope = new DomainEventEnvelope(
                    claimed.getEventId(),
                    claimed.getEventType(),
                    claimed.getOccurredAt(),
                    payload
            );
            if (publisherConfirmEnabled) {
                CorrelationData correlationData = new CorrelationData(claimed.getEventId());
                rabbitTemplate.convertAndSend(claimed.getExchangeName(), claimed.getRoutingKey(), envelope, correlationData);
                CorrelationData.Confirm confirm = correlationData.getFuture()
                        .get(publisherConfirmTimeoutMs, TimeUnit.MILLISECONDS);
                if (confirm == null || !confirm.isAck()) {
                    String reason = confirm != null && confirm.getReason() != null
                            ? confirm.getReason()
                            : "Confirmation negative (NACK) du broker RabbitMQ";
                    throw new AmqpException("Confirmation RabbitMQ echouee : " + reason);
                }
                if (correlationData.getReturned() != null) {
                    throw new AmqpException("Message retourne par RabbitMQ (non routable, replyCode="
                            + correlationData.getReturned().getReplyCode() + ")");
                }
            } else {
                rabbitTemplate.convertAndSend(claimed.getExchangeName(), claimed.getRoutingKey(), envelope);
            }
            dispatchExecutor.markSent(claimed.getId());
            log.info("Evenement publie sur RabbitMQ [exchange={}, routingKey={}, type={}, eventId={}]",
                    claimed.getExchangeName(), claimed.getRoutingKey(), claimed.getEventType(), claimed.getEventId());
        } catch (AmqpException ex) {
            dispatchExecutor.recordFailure(claimed.getId(), ex.getMessage(), false);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            dispatchExecutor.recordFailure(claimed.getId(), "Attente confirmation RabbitMQ interrompue", false);
        } catch (ExecutionException | TimeoutException ex) {
            dispatchExecutor.recordFailure(claimed.getId(), "Timeout ou erreur de confirmation RabbitMQ : " + ex.getMessage(), false);
        } catch (JsonProcessingException ex) {
            dispatchExecutor.recordFailure(claimed.getId(), "Deserialisation JSON impossible", true);
        } catch (RuntimeException ex) {
            dispatchExecutor.recordFailure(claimed.getId(), "Erreur inattendue lors de la diffusion : " + ex.getMessage(), false);
        }
    }
}
