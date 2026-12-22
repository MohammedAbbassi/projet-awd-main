package com.startup.builder.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Consumes project domain events from the durable project event queue. */
@Component
public class StartupProjectEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(StartupProjectEventConsumer.class);

    @RabbitListener(queues = RabbitMqConfiguration.PROJECT_EVENTS_QUEUE)
    public void handleProjectEvent(StartupProjectEvent event) {
        if (event == null) {
            log.warn("Ignoring empty startup project event");
            return;
        }
        log.info("Received startup project event: action={}, projectId={}, ownerId={}, occurredAt={}",
                safe(event.action()), event.projectId(), event.ownerId(), event.occurredAt());
    }

    private String safe(String value) {
        if (value == null) return "UNKNOWN";
        String normalized = value.replaceAll("[\\r\\n\\t]", "_");
        return normalized.length() > 40 ? normalized.substring(0, 40) : normalized;
    }
}
