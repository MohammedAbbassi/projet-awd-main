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
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    private final ApplicationEventPublisher springEventPublisher;
    private final ObjectMapper objectMapper;

    @Value("${marketing.events.exchange:tijara.events}")
    private String exchange;

    @Value("${marketing.events.routing-keys.post-published:marketing.post.published}")
    private String postPublishedRoutingKey;

    @Value("${marketing.events.routing-keys.campaign-scheduled:marketing.campaign.scheduled}")
    private String campaignScheduledRoutingKey;

    @Value("${marketing.events.routing-keys.campaign-published:marketing.campaign.published}")
    private String campaignPublishedRoutingKey;

    @Value("${marketing.events.rabbitmq-enabled:true}")
    private boolean rabbitmqEnabled;

    public MarketingEventPublisher(RabbitTemplate rabbitTemplate,
                                   OutboxEventRepository outboxRepository,
                                   ApplicationEventPublisher springEventPublisher,
                                   ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.outboxRepository = outboxRepository;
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
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onOutboxCreated(OutboxCreatedEvent event) {
        if (!rabbitmqEnabled) {
            return;
        }
        outboxRepository.findById(event.outboxId()).ifPresent(this::dispatchSingle);
    }

    @Scheduled(fixedDelayString = "${marketing.outbox.fixed-delay-ms:30000}")
    @Transactional
    public void flushPendingOutboxEvents() {
        if (!rabbitmqEnabled) {
            return;
        }
        List<OutboxEvent> pending = outboxRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        for (OutboxEvent outbox : pending) {
            dispatchSingle(outbox);
        }
    }

    private void dispatchSingle(OutboxEvent outbox) {
        if (outbox.getStatus() == OutboxStatus.SENT) {
            return;
        }
        try {
            Map<String, Object> payload = objectMapper.readValue(outbox.getPayloadJson(), MAP_TYPE);
            DomainEventEnvelope envelope = new DomainEventEnvelope(
                    outbox.getEventId(),
                    outbox.getEventType(),
                    outbox.getOccurredAt(),
                    payload
            );
            rabbitTemplate.convertAndSend(outbox.getExchangeName(), outbox.getRoutingKey(), envelope);
            outbox.setStatus(OutboxStatus.SENT);
            outbox.setSentAt(LocalDateTime.now());
            outbox.setLastError(null);
            outboxRepository.save(outbox);
            log.info("Evenement publie sur RabbitMQ [exchange={}, routingKey={}, type={}, eventId={}]",
                    outbox.getExchangeName(), outbox.getRoutingKey(), outbox.getEventType(), outbox.getEventId());
        } catch (AmqpException ex) {
            outbox.setAttemptCount(outbox.getAttemptCount() + 1);
            String msg = ex.getMessage();
            outbox.setLastError(msg != null && msg.length() > 500 ? msg.substring(0, 500) : msg);
            outboxRepository.save(outbox);
            log.warn("RabbitMQ indisponible (evenement {} conserve en outbox PENDING, tentative={}) : {}",
                    outbox.getEventId(), outbox.getAttemptCount(), ex.getMessage());
        } catch (JsonProcessingException ex) {
            outbox.setStatus(OutboxStatus.FAILED);
            outbox.setLastError("Deserialisation JSON impossible");
            outboxRepository.save(outbox);
        }
    }
}
