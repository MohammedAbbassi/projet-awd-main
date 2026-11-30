package com.tijara360.analytics.messaging;

import com.tijara360.analytics.config.RabbitConfig;
import com.tijara360.analytics.dto.Events;
import com.tijara360.analytics.service.EventIngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Asynchronous ingestion listeners: each business event updates the
 * stored statistics in near real-time without blocking transactional flows.
 */
@Component
public class BusinessEventListeners {

    private static final Logger log = LoggerFactory.getLogger(BusinessEventListeners.class);

    private final EventIngestionService ingestionService;

    public BusinessEventListeners(EventIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_ORDER_CREATED)
    public void onOrderCreated(Events.OrderCreated event) {
        log.info("Consuming OrderCreated: orderId={}, storeId={}", event.orderId(), event.storeId());
        ingestionService.ingestOrderCreated(event);
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_USER_REGISTERED)
    public void onUserRegistered(Events.UserRegistered event) {
        log.info("Consuming UserRegistered: userId={}", event.userId());
        ingestionService.ingestUserRegistered(event);
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_POST_PUBLISHED)
    public void onPostPublished(Events.PostPublished event) {
        log.info("Consuming PostPublished: postId={}, storeId={}", event.postId(), event.storeId());
        ingestionService.ingestPostPublished(event);
    }
}
