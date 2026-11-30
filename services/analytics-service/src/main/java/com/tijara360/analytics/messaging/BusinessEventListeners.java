package com.tijara360.analytics.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tijara360.analytics.config.RabbitConfig;
import com.tijara360.analytics.service.EventIngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Asynchronous ingestion listeners: each business event updates the
 * stored statistics in near real-time without blocking transactional flows.
 *
 * Payloads are parsed leniently as JSON because peer services own their own
 * DTO shapes (bounded context autonomy). Only the fields the Analytics
 * domain needs are extracted; everything else is ignored.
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
            JsonNode node = readTree(message);
            long orderId = longOr(node, "orderId", "order_id", "id", 0L);
            long storeId = longOr(node, "storeId", "store_id", 0L);
            double amount = doubleOr(node, "totalAmount", "total_amount", "amount", "total", 0.0);
            List<EventIngestionService.ProductSale> items = extractItems(node);
            LocalDateTime occurredAt = dateOr(node, "occurredAt", "occurred_at", "createdAt", "created_at");

            log.info("Consuming OrderCreated: orderId={}, storeId={}, amount={}", orderId, storeId, amount);
            ingestionService.ingestOrderCreated(storeId, amount, items, occurredAt);
        } catch (Exception e) {
            log.warn("Dropping unparseable OrderCreated payload: {} ({})", body(message), e.getMessage());
        }
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_USER_REGISTERED)
    public void onUserRegistered(Message message) {
        try {
            JsonNode node = readTree(message);
            long userId = longOr(node, "userId", "user_id", "id", 0L);
            log.info("Consuming UserRegistered: userId={}", userId);
            ingestionService.ingestUserRegistered(userId);
        } catch (Exception e) {
            log.warn("Dropping unparseable UserRegistered payload: {} ({})", body(message), e.getMessage());
        }
    }

    @RabbitListener(queues = RabbitConfig.QUEUE_POST_PUBLISHED)
    public void onPostPublished(Message message) {
        try {
            JsonNode node = readTree(message);
            long postId = longOr(node, "postId", "post_id", "id", 0L);
            long storeId = longOr(node, "storeId", "store_id", 0L);
            log.info("Consuming PostPublished: postId={}, storeId={}", postId, storeId);
            ingestionService.ingestPostPublished(postId, storeId);
        } catch (Exception e) {
            log.warn("Dropping unparseable PostPublished payload: {} ({})", body(message), e.getMessage());
        }
    }

    // --- lenient JSON helpers -------------------------------------------------

    /** Reads the raw AMQP body, tolerating double-encoded JSON strings. */
    private JsonNode readTree(Message message) throws Exception {
        String raw = body(message);
        JsonNode node = objectMapper.readTree(raw);
        if (node.isTextual()) {
            node = objectMapper.readTree(node.asText());
        }
        return node;
    }

    private String body(Message message) {
        return new String(message.getBody(), java.nio.charset.StandardCharsets.UTF_8);
    }

    private List<EventIngestionService.ProductSale> extractItems(JsonNode node) {
        List<EventIngestionService.ProductSale> items = new ArrayList<>();
        JsonNode array = firstPresent(node, "items", "orderItems", "order_items", "products", "lines");
        if (array == null || !array.isArray()) {
            return items;
        }
        for (JsonNode item : array) {
            String name = textOr(item, "productName", "product_name", "name", "item", "unknown");
            int quantity = (int) doubleOr(item, "quantity", "qty", "units", 1L);
            double unitPrice = doubleOr(item, "unitPrice", "unit_price", "price", 0.0);
            items.add(new EventIngestionService.ProductSale(name, quantity, unitPrice));
        }
        return items;
    }

    private JsonNode firstPresent(JsonNode node, String... fields) {
        for (String f : fields) {
            if (node.hasNonNull(f)) {
                return node.get(f);
            }
        }
        return null;
    }

    private long longOr(JsonNode node, String[] fields, long fallback) {
        for (String f : fields) {
            if (node.hasNonNull(f) && node.get(f).canConvertToLong()) {
                return node.get(f).asLong();
            }
        }
        return fallback;
    }

    private long longOr(JsonNode node, String a, String b, long fallback) {
        return longOr(node, new String[]{a, b}, fallback);
    }

    private long longOr(JsonNode node, String a, String b, String c, long fallback) {
        return longOr(node, new String[]{a, b, c}, fallback);
    }

    private long longOr(JsonNode node, String a, String b, String c, String d, long fallback) {
        return longOr(node, new String[]{a, b, c, d}, fallback);
    }

    private double doubleOr(JsonNode node, String[] fields, double fallback) {
        for (String f : fields) {
            if (node.hasNonNull(f) && node.get(f).isNumber()) {
                return node.get(f).asDouble();
            }
        }
        return fallback;
    }

    private double doubleOr(JsonNode node, String a, String b, String c, double fallback) {
        return doubleOr(node, new String[]{a, b, c}, fallback);
    }

    private double doubleOr(JsonNode node, String a, String b, String c, String d, double fallback) {
        return doubleOr(node, new String[]{a, b, c, d}, fallback);
    }

    private double doubleOr(JsonNode node, String a, String b, String c, String d, String e, double fallback) {
        return doubleOr(node, new String[]{a, b, c, d, e}, fallback);
    }

    private String textOr(JsonNode node, String a, String b, String c, String d, String fallback) {
        for (String f : new String[]{a, b, c, d}) {
            if (node.hasNonNull(f) && node.get(f).isTextual()) {
                return node.get(f).asText();
            }
        }
        return fallback;
    }

    private LocalDateTime dateOr(JsonNode node, String... fields) {
        for (String f : fields) {
            if (node.hasNonNull(f)) {
                JsonNode v = node.get(f);
                // ISO-8601 text (e.g. 2026-11-30T22:00:00)
                if (v.isTextual()) {
                    try {
                        return LocalDateTime.parse(v.asText());
                    } catch (DateTimeParseException ignored) {
                        // fall through to numeric handling / next field
                    }
                }
                // Epoch seconds (peers serialize Instant/LocalDateTime as numbers)
                if (v.isNumber() && v.canConvertToLong()) {
                    return java.time.Instant.ofEpochMilli(v.asLong() * 1000)
                            .atZone(java.time.ZoneId.systemDefault())
                            .toLocalDateTime();
                }
            }
        }
        return LocalDateTime.now();
    }
}
