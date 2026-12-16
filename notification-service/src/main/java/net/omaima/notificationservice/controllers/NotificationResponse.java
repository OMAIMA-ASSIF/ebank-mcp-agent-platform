package net.omaima.notificationservice.controllers;

import net.omaima.notificationservice.entities.CreditRequestNotification;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID eventId,
        String reference,
        String decision,
        Instant occurredAt
) {

    public static NotificationResponse from(CreditRequestNotification notification) {
        return new NotificationResponse(
                notification.getEventId(),
                notification.getReference(),
                notification.getDecision().name(),
                notification.getOccurredAt()
        );
    }
}
