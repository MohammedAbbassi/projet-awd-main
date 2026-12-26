package com.startup.builder.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Publishes startup domain events to RabbitMQ using the platform event
 * envelope {@code {eventId, type, occurredAt, payload}}.
 *
 * <p>Publishing is best-effort: a broker outage must never break project
 * creation. The feature is disabled by default and enabled with
 * {@code RABBITMQ_ENABLED=true}.</p>
 */
@Component
public class ProjectEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ProjectEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final boolean enabled;
    private final String exchange;
    private final String routingKey;

    public ProjectEventPublisher(RabbitTemplate rabbitTemplate,
                                 @Value("${app.rabbitmq.enabled:false}") boolean enabled,
                                 @Value("${app.rabbitmq.exchange:tijara360.events}") String exchange,
                                 @Value("${app.rabbitmq.routing-key:project.created}") String routingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.enabled = enabled;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    public void publishProjectCreated(Long projectId, Integer ownerId, String sector, String projectName) {
        if (!enabled) {
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("projectId", projectId);
        payload.put("ownerId", ownerId);
        payload.put("sector", sector);
        payload.put("category", sector);
        payload.put("projectName", projectName);

        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("eventId", UUID.randomUUID().toString());
        envelope.put("type", "ProjectCreated");
        envelope.put("occurredAt", Instant.now().toString());
        envelope.put("payload", payload);

        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, envelope);
            log.info("Published ProjectCreated for projectId={}", projectId);
        } catch (Exception e) {
            log.warn("Could not publish ProjectCreated for projectId={}: {}", projectId, e.getMessage());
        }
    }
}
