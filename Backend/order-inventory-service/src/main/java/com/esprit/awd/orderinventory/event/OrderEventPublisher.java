package com.esprit.awd.orderinventory.event;

import com.esprit.awd.orderinventory.model.*;
import com.esprit.awd.orderinventory.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);
    private static final int MAX_RETRIES = 5;

    private final RabbitTemplate rabbitTemplate;
    private final OutboxEventRepository outboxEventRepository;
    private final ApplicationEventPublisher springEventPublisher;
    private final ObjectMapper objectMapper;

    @Value("${app.rabbitmq.enabled:true}")
    private boolean rabbitEnabled;

    @Value("${app.rabbitmq.exchange:tijara360.events}")
    private String exchange;

    @Value("${app.rabbitmq.routing-keys.order-created:order.created}")
    private String orderCreatedKey;

    @Value("${app.rabbitmq.routing-keys.order-cancelled:order.cancelled}")
    private String orderCancelledKey;

    @Value("${app.rabbitmq.routing-keys.order-status-updated:order.status.updated}")
    private String orderStatusUpdatedKey;

    @Value("${app.rabbitmq.routing-keys.stock-low:inventory.stock.low}")
    private String stockLowKey;

    public OrderEventPublisher(RabbitTemplate rabbitTemplate,
                               OutboxEventRepository outboxEventRepository,
                               ApplicationEventPublisher springEventPublisher,
                               ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.outboxEventRepository = outboxEventRepository;
        this.springEventPublisher = springEventPublisher;
        this.objectMapper = objectMapper;
    }

    public void publishOrderCreated(Order order) {
        OrderCreatedPayload payload = new OrderCreatedPayload(order.getId(), order.getStoreId(), order.getTotalAmount());
        enqueueOutbox(orderCreatedKey, new DomainEvent<>("OrderCreated", MDC.get("correlationId"), payload));
    }

    public void publishOrderStatusUpdated(Order order, OrderStatus previousStatus) {
        OrderStatusChangedPayload payload = new OrderStatusChangedPayload(
                order.getId(),
                order.getStoreId(),
                previousStatus.name(),
                order.getStatus().name()
        );
        String type = order.getStatus() == OrderStatus.CANCELLED ? "OrderCancelled" : "OrderStatusUpdated";
        String routingKey = order.getStatus() == OrderStatus.CANCELLED ? orderCancelledKey : orderStatusUpdatedKey;
        enqueueOutbox(routingKey, new DomainEvent<>(type, MDC.get("correlationId"), payload));
    }

    public void publishStockLow(Inventory inventory) {
        StockLowPayload payload = new StockLowPayload(
                inventory.getProductId(),
                inventory.getQuantityAvailable(),
                inventory.getMinimumQuantity()
        );
        enqueueOutbox(stockLowKey, new DomainEvent<>("StockLow", MDC.get("correlationId"), payload));
    }

    private void enqueueOutbox(String routingKey, DomainEvent<?> event) {
        OutboxEvent outbox = new OutboxEvent();
        outbox.setEventId(event.getEventId());
        outbox.setEventType(event.getType());
        outbox.setRoutingKey(routingKey);
        outbox.setCorrelationId(event.getCorrelationId());
        outbox.setOccurredAt(event.getOccurredAt());
        outbox.setStatus(OutboxEventStatus.PENDING);
        try {
            outbox.setPayloadJson(objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Impossible de serialiser l'evenement outbox " + event.getType(), ex);
        }

        OutboxEvent saved = outboxEventRepository.save(outbox);
        springEventPublisher.publishEvent(new OutboxCreatedSignal(saved.getId(), event));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onOutboxCommitted(OutboxCreatedSignal signal) {
        outboxEventRepository.findById(signal.outboxId()).ifPresent(outbox -> dispatchOutbox(outbox, signal.event()));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void flushPendingOutbox() {
        List<OutboxEvent> pending = outboxEventRepository
                .findTop50ByStatusInAndRetryCountLessThanOrderByCreatedAtAsc(
                        List.of(OutboxEventStatus.PENDING, OutboxEventStatus.FAILED),
                        MAX_RETRIES
                );
        for (OutboxEvent outbox : pending) {
            try {
                DomainEvent<?> event = objectMapper.readValue(outbox.getPayloadJson(), DomainEvent.class);
                dispatchOutbox(outbox, event);
            } catch (Exception ex) {
                markFailed(outbox, ex.getMessage());
            }
        }
    }

    private void dispatchOutbox(OutboxEvent outbox, DomainEvent<?> event) {
        if (outbox.getStatus() == OutboxEventStatus.SENT) {
            return;
        }
        if (!rabbitEnabled) {
            log.debug("Publication RabbitMQ desactivee (outbox conservee PENDING) pour {} [{}]",
                    outbox.getEventType(), outbox.getEventId());
            return;
        }
        try {
            rabbitTemplate.convertAndSend(exchange, outbox.getRoutingKey(), event, message -> {
                if (outbox.getCorrelationId() != null) {
                    message.getMessageProperties().setHeader("X-Correlation-Id", outbox.getCorrelationId());
                }
                message.getMessageProperties().setMessageId(outbox.getEventId());
                return message;
            });
            outbox.setStatus(OutboxEventStatus.SENT);
            outbox.setSentAt(LocalDateTime.now());
            outbox.setLastError(null);
            outboxEventRepository.save(outbox);
            log.info("Evenement outbox publie [{}] sur {}/{} (eventId={}, correlationId={})",
                    outbox.getEventType(), exchange, outbox.getRoutingKey(), outbox.getEventId(), outbox.getCorrelationId());
        } catch (Exception ex) {
            markFailed(outbox, ex.getMessage());
            log.warn("Echec publication RabbitMQ pour {} (eventId={}) : {}",
                    outbox.getEventType(), outbox.getEventId(), ex.getMessage());
        }
    }

    private void markFailed(OutboxEvent outbox, String errorMessage) {
        outbox.setStatus(OutboxEventStatus.FAILED);
        outbox.setRetryCount(outbox.getRetryCount() + 1);
        if (errorMessage != null && errorMessage.length() > 490) {
            outbox.setLastError(errorMessage.substring(0, 490));
        } else {
            outbox.setLastError(errorMessage);
        }
        outboxEventRepository.save(outbox);
    }

    public record OutboxCreatedSignal(Long outboxId, DomainEvent<?> event) {
    }
}
