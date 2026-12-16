package net.omaima.notificationservice.services;

import net.omaima.notificationservice.entities.CreditRequestNotification;
import net.omaima.notificationservice.events.CreditRequestDecisionEvent;
import net.omaima.notificationservice.repositories.CreditRequestNotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.cloud.discovery.enabled=false")
@Import(NotificationService.class)
class NotificationServiceTests {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private CreditRequestNotificationRepository repository;

    @Test
    void storesDecisionOnceAndReturnsItOnlyForItsClient() {
        UUID eventId = UUID.randomUUID();
        Instant occurredAt = Instant.parse("2026-12-10T12:00:00Z");
        CreditRequestDecisionEvent event = new CreditRequestDecisionEvent(
                eventId,
                "CREDIT_REQUEST_DECIDED",
                "CR-test",
                "client-a",
                "ACCEPTED",
                occurredAt
        );

        assertThat(notificationService.recordDecision(event)).isTrue();
        assertThat(notificationService.recordDecision(event)).isFalse();

        assertThat(repository.count()).isEqualTo(1);
        assertThat(notificationService.findAllForClient("client-a"))
                .singleElement()
                .satisfies(notification -> {
                    assertThat(notification.getEventId()).isEqualTo(eventId);
                    assertThat(notification.getReference()).isEqualTo("CR-test");
                    assertThat(notification.getDecision())
                            .isEqualTo(CreditRequestNotification.CreditDecision.ACCEPTED);
                    assertThat(notification.getOccurredAt()).isEqualTo(occurredAt);
                });
        assertThat(notificationService.findAllForClient("client-b")).isEmpty();
    }

    @Test
    void doesNotPersistCreationEvents() {
        CreditRequestDecisionEvent event = new CreditRequestDecisionEvent(
                UUID.randomUUID(),
                "CREDIT_REQUEST_CREATED",
                "CR-created",
                "client-a",
                null,
                Instant.now()
        );

        assertThat(notificationService.recordDecision(event)).isFalse();
        assertThat(repository.count()).isZero();
    }

    @Test
    void rejectsMalformedDecisionEventsSoKafkaCanRetryThem() {
        CreditRequestDecisionEvent event = new CreditRequestDecisionEvent(
                UUID.randomUUID(),
                "CREDIT_REQUEST_DECIDED",
                "CR-incomplete",
                "client-a",
                null,
                Instant.now()
        );

        assertThatThrownBy(() -> notificationService.recordDecision(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("missing required fields");
        assertThat(repository.count()).isZero();
    }
}
