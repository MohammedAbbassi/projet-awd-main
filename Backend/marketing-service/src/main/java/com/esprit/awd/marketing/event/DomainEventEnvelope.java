package com.esprit.awd.marketing.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Enveloppe standardisee des evenements Tijara360 : { eventId, type, occurredAt, payload }.
 */
public class DomainEventEnvelope {

    private String eventId;
    private String type;
    private Instant occurredAt;
    private Map<String, Object> payload;

    public DomainEventEnvelope() {}

    public DomainEventEnvelope(String eventId, String type, Instant occurredAt, Map<String, Object> payload) {
        this.eventId = eventId;
        this.type = type;
        this.occurredAt = occurredAt;
        this.payload = payload;
    }

    public DomainEventEnvelope(String type, Map<String, Object> payload) {
        this(UUID.randomUUID().toString(), type, Instant.now(), payload);
    }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
    public Map<String, Object> getPayload() { return payload; }
    public void setPayload(Map<String, Object> payload) { this.payload = payload; }
}
