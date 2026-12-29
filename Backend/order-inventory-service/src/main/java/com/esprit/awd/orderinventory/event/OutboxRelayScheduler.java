package com.esprit.awd.orderinventory.event;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.rabbitmq.enabled", havingValue = "true")
public class OutboxRelayScheduler {

    private final OrderEventPublisher orderEventPublisher;

    public OutboxRelayScheduler(OrderEventPublisher orderEventPublisher) {
        this.orderEventPublisher = orderEventPublisher;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:5000}")
    public void relayPendingEvents() {
        orderEventPublisher.flushPendingOutbox();
    }
}
