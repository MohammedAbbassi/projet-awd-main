package com.tijara360.analytics.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Message;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeParseException;

/**
 * Lenient parser shared by the RabbitMQ listeners.
 *
 * <p>Peer services own their DTO shapes, so the listeners accept both the
 * common envelope {@code {eventId, type, occurredAt, payload}} and flat
 * payloads, snake_case or camelCase field names, and ISO-8601 or epoch
 * timestamps.</p>
 */
final class EventSupport {

    private static final String[] TIMESTAMP_FIELDS = {
            "occurredAt", "occurred_at", "publishedAt", "published_at",
            "createdAt", "created_at", "collectedAt", "collected_at", "timestamp", "time"
    };

    private EventSupport() {
    }

    static JsonNode parse(Message message, ObjectMapper mapper) throws Exception {
        String raw = new String(message.getBody(), StandardCharsets.UTF_8);
        JsonNode root = mapper.readTree(raw);
        while (root != null && root.isTextual()) {
            root = mapper.readTree(root.asText());
        }
        return root;
    }

    /** Unwraps {@code payload} when present; otherwise the root object is the payload. */
    static JsonNode payload(JsonNode root, ObjectMapper mapper) throws Exception {
        if (root == null) {
            return null;
        }
        JsonNode payload = root.get("payload");
        if (payload == null || payload.isNull()) {
            return root;
        }
        if (payload.isTextual()) {
            JsonNode parsed = mapper.readTree(payload.asText());
            return parsed != null ? parsed : payload;
        }
        return payload;
    }

    static LocalDateTime occurredAt(JsonNode payload, JsonNode root) {
        LocalDateTime fromPayload = dateFrom(payload);
        if (fromPayload != null) {
            return fromPayload;
        }
        LocalDateTime fromRoot = dateFrom(root);
        return fromRoot != null ? fromRoot : LocalDateTime.now();
    }

    static long longOr(JsonNode node, long fallback, String... fields) {
        if (node == null) {
            return fallback;
        }
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value == null || value.isNull()) {
                continue;
            }
            if (value.isNumber()) {
                return value.asLong();
            }
            if (value.isTextual()) {
                try {
                    return Long.parseLong(value.asText().trim());
                } catch (NumberFormatException ignored) {
                    // try next field
                }
            }
        }
        return fallback;
    }

    static Long nullableLong(JsonNode node, String... fields) {
        if (node == null) {
            return null;
        }
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value != null && !value.isNull()) {
                if (value.isNumber()) {
                    return value.asLong();
                }
                if (value.isTextual()) {
                    try {
                        return Long.parseLong(value.asText().trim());
                    } catch (NumberFormatException ignored) {
                        // try next field
                    }
                }
            }
        }
        return null;
    }

    static double doubleOr(JsonNode node, double fallback, String... fields) {
        Double value = nullableDouble(node, fields);
        return value != null ? value : fallback;
    }

    static Double nullableDouble(JsonNode node, String... fields) {
        if (node == null) {
            return null;
        }
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value == null || value.isNull()) {
                continue;
            }
            if (value.isNumber()) {
                return value.asDouble();
            }
            if (value.isTextual()) {
                try {
                    return Double.parseDouble(value.asText().trim());
                } catch (NumberFormatException ignored) {
                    // try next field
                }
            }
        }
        return null;
    }

    static String textOr(JsonNode node, String fallback, String... fields) {
        if (node == null) {
            return fallback;
        }
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value != null && !value.isNull()) {
                return value.asText();
            }
        }
        return fallback;
    }

    static JsonNode firstPresent(JsonNode node, String... fields) {
        if (node == null) {
            return null;
        }
        for (String field : fields) {
            if (node.hasNonNull(field)) {
                return node.get(field);
            }
        }
        return null;
    }

    private static LocalDateTime dateFrom(JsonNode node) {
        if (node == null) {
            return null;
        }
        for (String field : TIMESTAMP_FIELDS) {
            JsonNode value = node.get(field);
            if (value == null || value.isNull()) {
                continue;
            }
            if (value.isTextual()) {
                LocalDateTime parsed = parseTextualDate(value.asText());
                if (parsed != null) {
                    return parsed;
                }
            }
            if (value.isNumber()) {
                long numeric = value.asLong();
                Instant instant = Math.abs(numeric) >= 100_000_000_000L
                        ? Instant.ofEpochMilli(numeric)
                        : Instant.ofEpochSecond(numeric);
                return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
            }
        }
        return null;
    }

    private static LocalDateTime parseTextualDate(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.ofInstant(Instant.parse(trimmed), ZoneId.systemDefault());
        } catch (DateTimeParseException ignored) {
            // not an Instant
        }
        try {
            return OffsetDateTime.parse(trimmed).toLocalDateTime();
        } catch (DateTimeParseException ignored) {
            // not an OffsetDateTime
        }
        try {
            return LocalDateTime.parse(trimmed);
        } catch (DateTimeParseException ignored) {
            // not a LocalDateTime
        }
        try {
            return LocalDate.parse(trimmed).atStartOfDay();
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }
}
