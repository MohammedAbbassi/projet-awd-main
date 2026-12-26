package com.startup.builder.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class StartupProjectEventRelay {
    private final RabbitTemplate rabbitTemplate;

    public StartupProjectEventRelay(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(StartupProjectEvent event) {
        rabbitTemplate.convertAndSend(RabbitMqConfiguration.EXCHANGE,
                "startup.project." + event.action().toLowerCase(), event);
    }
}
