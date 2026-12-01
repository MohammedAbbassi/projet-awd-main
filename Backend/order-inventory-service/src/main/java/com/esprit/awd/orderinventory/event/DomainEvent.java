package com.esprit.awd.orderinventory.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Enveloppe commune des evenements metier (Slide 26) :
 * { eventId, type, occurredAt, payload }
 */
public class DomainEvent<T> {

    private String eventId;
    private String type;
    private Instant occurredAt;
    private T payload;

    public DomainEvent() {
    }

    public DomainEvent(String type, T payload) {
        this.eventId = UUID.randomUUID().toString();
        this.type = type;
        this.occurredAt = Instant.now();
        this.payload = payload;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Instant occurredAt) {
        this.occurredAt = occurredAt;
    }

    public T getPayload() {
        return payload;
    }

    public void setPayload(T payload) {
        this.payload = payload;
    }
}
