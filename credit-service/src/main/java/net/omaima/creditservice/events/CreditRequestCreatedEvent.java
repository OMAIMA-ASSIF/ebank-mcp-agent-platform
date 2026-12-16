package net.omaima.creditservice.events;

import net.omaima.creditservice.entities.CreditRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreditRequestCreatedEvent(
        UUID eventId,
        String eventType,
        String reference,
        String clientSubject,
        BigDecimal amount,
        Integer duration,
        String status,
        String channel,
        Instant occurredAt
) {

    public static CreditRequestCreatedEvent from(CreditRequest request) {
        return new CreditRequestCreatedEvent(
                UUID.randomUUID(),
                "CREDIT_REQUEST_CREATED",
                request.getReference(),
                request.getClientSubject(),
                request.getAmount(),
                request.getDuration(),
                request.getStatus().name(),
                request.getChannel().name(),
                request.getSubmittedAt()
        );
    }
}
