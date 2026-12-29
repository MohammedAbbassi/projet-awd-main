package com.esprit.awd.orderinventory.event;

import org.slf4j.MDC;

import java.time.Instant;
import java.util.UUID;

/**
 * Enveloppe commune des evenements metier :
 * { eventId, type, occurredAt, correlationId, payload }
 */
public class DomainEvent<T> {

    private String eventId;
    private String type;
    private Instant occurredAt;
    private String correlationId;
    private T payload;

    public DomainEvent() {
    }

    public DomainEvent(String type, T payload) {
        this(type, MDC.get("correlationId"), payload);
    }

    public DomainEvent(String type, String correlationId, T payload) {
        this.eventId = UUID.randomUUID().toString();
        this.type = type;
        this.occurredAt = Instant.now();
        this.correlationId = (correlationId != null && !correlationId.isBlank())
                ? correlationId
                : UUID.randomUUID().toString();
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

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public T getPayload() {
        return payload;
    }

    public void setPayload(T payload) {
        this.payload = payload;
    }
}
