package com.tijara360.analytics.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tijara360.analytics.config.RabbitConfig;
import com.tijara360.analytics.service.EventIngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Asynchronous ingestion listeners for the remaining business events:
 * OrderCreated, UserRegistered and PostPublished. Each updates stored
 * statistics in near real-time without blocking transactional flows.
 */
@Component
public class BusinessEventListeners {

    private static final Logger log = LoggerFactory.getLogger(BusinessEventListeners.class);

    private final EventIngestionService ingestionService;
    private final ObjectMapper objectMapper;

    public BusinessEventListeners(EventIngestionService ingestionService, ObjectMapper objectMapper) {
        this.ingestionService = ingestionService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_ORDER_CREATED)
    public void onOrderCreated(Message message) {
        try {
            JsonNode root = EventSupport.parse(message, objectMapper);
            JsonNode payload = EventSupport.payload(root, objectMapper);

            long orderId = EventSupport.longOr(payload, 0L, "orderId", "order_id", "id");
            long storeId = EventSupport.longOr(payload, 0L, "storeId", "store_id");
            double amount = EventSupport.doubleOr(payload, 0.0,
                    "totalAmount", "total_amount", "amount", "total");
            List<EventIngestionService.ProductSale> items = extractItems(payload);
            LocalDateTime occurredAt = EventSupport.occurredAt(payload, root);

            log.info("Consuming OrderCreated: orderId={}, storeId={}, amount={}", orderId, storeId, amount);
            ingestionService.ingestOrderCreated(storeId, amount, items, occurredAt);
        } catch (Exception e) {
            log.warn("Dropping unparseable OrderCreated payload: {} ({})", rawBody(message), e.getMessage());
        }
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_USER_REGISTERED)
    public void onUserRegistered(Message message) {
        try {
            JsonNode root = EventSupport.parse(message, objectMapper);
            JsonNode payload = EventSupport.payload(root, objectMapper);

            long userId = EventSupport.longOr(payload, 0L, "userId", "user_id", "id");
            String email = EventSupport.textOr(payload, null, "email", "username", "subject");
            LocalDateTime occurredAt = EventSupport.occurredAt(payload, root);

            log.info("Consuming UserRegistered: userId={}", userId);
            ingestionService.ingestUserRegistered(userId, email, occurredAt);
        } catch (Exception e) {
            log.warn("Dropping unparseable UserRegistered payload: {} ({})", rawBody(message), e.getMessage());
        }
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_POST_PUBLISHED)
    public void onPostPublished(Message message) {
        try {
            JsonNode root = EventSupport.parse(message, objectMapper);
            JsonNode payload = EventSupport.payload(root, objectMapper);

            long postId = EventSupport.longOr(payload, 0L, "postId", "post_id", "id");
            long storeId = EventSupport.longOr(payload, 0L, "storeId", "store_id");
            String platform = EventSupport.textOr(payload, null, "platform", "channel", "socialChannel");
            Double reach = EventSupport.nullableDouble(payload, "reach", "impressions", "views");
            LocalDateTime occurredAt = EventSupport.occurredAt(payload, root);

            log.info("Consuming PostPublished: postId={}, storeId={}, platform={}", postId, storeId, platform);
            ingestionService.ingestPostPublished(postId, storeId, platform, reach, occurredAt);
        } catch (Exception e) {
            log.warn("Dropping unparseable PostPublished payload: {} ({})", rawBody(message), e.getMessage());
        }
    }

    private List<EventIngestionService.ProductSale> extractItems(JsonNode node) {
        List<EventIngestionService.ProductSale> items = new ArrayList<>();
        JsonNode array = EventSupport.firstPresent(node, "items", "orderItems", "order_items", "products", "lines");
        if (array == null || !array.isArray()) {
            return items;
        }
        for (JsonNode item : array) {
            String name = EventSupport.textOr(item, "unknown",
                    "productName", "product_name", "name", "item");
            int quantity = (int) EventSupport.doubleOr(item, 1.0, "quantity", "qty", "units");
            double unitPrice = EventSupport.doubleOr(item, 0.0, "unitPrice", "unit_price", "price");
            items.add(new EventIngestionService.ProductSale(name, quantity, unitPrice));
        }
        return items;
    }

    private String rawBody(Message message) {
        return new String(message.getBody(), StandardCharsets.UTF_8);
    }
}
