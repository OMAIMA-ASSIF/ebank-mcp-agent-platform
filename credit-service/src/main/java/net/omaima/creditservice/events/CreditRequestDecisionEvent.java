package net.omaima.creditservice.events;

import net.omaima.creditservice.entities.CreditRequest;

import java.time.Instant;
import java.util.UUID;

public record CreditRequestDecisionEvent(
        UUID eventId,
        String eventType,
        String reference,
        String clientSubject,
        String decision,
        Instant occurredAt
) {

    public static CreditRequestDecisionEvent from(CreditRequest request) {
        return new CreditRequestDecisionEvent(
                UUID.randomUUID(),
                "CREDIT_REQUEST_DECIDED",
                request.getReference(),
                request.getClientSubject(),
                request.getStatus().name(),
                request.getDecidedAt()
        );
    }
}
