package net.omaima.notificationservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import net.omaima.notificationservice.events.CreditRequestDecisionEvent;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "credit_request_notifications")
public class CreditRequestNotification {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "client_subject", nullable = false, updatable = false, length = 255)
    private String clientSubject;

    @Column(name = "credit_request_reference", nullable = false, updatable = false, length = 40)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private CreditDecision decision;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected CreditRequestNotification() {
    }

    private CreditRequestNotification(
            UUID eventId,
            String clientSubject,
            String reference,
            CreditDecision decision,
            Instant occurredAt
    ) {
        this.eventId = eventId;
        this.clientSubject = clientSubject;
        this.reference = reference;
        this.decision = decision;
        this.occurredAt = occurredAt;
    }

    public static CreditRequestNotification from(CreditRequestDecisionEvent event) {
        return new CreditRequestNotification(
                event.eventId(),
                event.clientSubject(),
                event.reference(),
                CreditDecision.valueOf(event.decision()),
                event.occurredAt()
        );
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getClientSubject() {
        return clientSubject;
    }

    public String getReference() {
        return reference;
    }

    public CreditDecision getDecision() {
        return decision;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public enum CreditDecision {
        ACCEPTED,
        REFUSED
    }
}
