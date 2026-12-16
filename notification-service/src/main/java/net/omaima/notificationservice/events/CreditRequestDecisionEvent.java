package net.omaima.notificationservice.events;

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
}
