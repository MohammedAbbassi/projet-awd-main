package com.esprit.awd.identity.event;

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
 * Publishes identity domain events to RabbitMQ using the platform event
 * envelope {@code {eventId, type, occurredAt, payload}}.
 *
 * <p>Publishing is best-effort: a broker outage must never break user
 * registration. The feature is disabled by default and enabled with
 * {@code RABBITMQ_ENABLED=true}.</p>
 */
@Component
public class UserEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(UserEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final boolean enabled;
    private final String exchange;
    private final String routingKey;

    public UserEventPublisher(RabbitTemplate rabbitTemplate,
                              @Value("${app.rabbitmq.enabled:false}") boolean enabled,
                              @Value("${app.rabbitmq.exchange:tijara360.events}") String exchange,
                              @Value("${app.rabbitmq.routing-key:user.registered}") String routingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.enabled = enabled;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    public void publishUserRegistered(Long userId, String email, String role) {
        if (!enabled) {
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("userId", userId);
        payload.put("email", email);
        payload.put("role", role);

        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("eventId", UUID.randomUUID().toString());
        envelope.put("type", "UserRegistered");
        envelope.put("occurredAt", Instant.now().toString());
        envelope.put("payload", payload);

        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, envelope);
            log.info("Published UserRegistered for userId={}", userId);
        } catch (Exception e) {
            log.warn("Could not publish UserRegistered for userId={}: {}", userId, e.getMessage());
        }
    }
}
