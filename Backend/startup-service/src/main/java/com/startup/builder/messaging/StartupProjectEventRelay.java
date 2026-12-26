package com.startup.builder.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Locale;

@Component
public class StartupProjectEventRelay {
    private static final Logger log = LoggerFactory.getLogger(StartupProjectEventRelay.class);

    private final RabbitTemplate rabbitTemplate;

    public StartupProjectEventRelay(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(StartupProjectEvent event) {
        String routingKey = "startup.project." + event.action().toLowerCase(Locale.ROOT);
        try {
            rabbitTemplate.convertAndSend(RabbitMqConfiguration.EXCHANGE, routingKey, event);
            log.info("Published startup event: projectId={}, action={}", event.projectId(), event.action());
        } catch (Exception ex) {
            log.warn("Project {} was saved but its Analytics event could not be published: {}",
                    event.projectId(), ex.getMessage());
        }
    }
}