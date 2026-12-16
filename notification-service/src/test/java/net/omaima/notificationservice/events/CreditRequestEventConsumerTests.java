package net.omaima.notificationservice.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.omaima.notificationservice.services.NotificationService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class CreditRequestEventConsumerTests {

    private final NotificationService notificationService = mock(NotificationService.class);
    private final CreditRequestEventConsumer consumer =
            new CreditRequestEventConsumer(new ObjectMapper().findAndRegisterModules(), notificationService);

    @Test
    void forwardsDecisionEventsAndIgnoresCreationEvents() {
        UUID eventId = UUID.randomUUID();
        Instant occurredAt = Instant.parse("2026-12-10T12:00:00Z");
        consumer.consume("""
                {
                  "eventId": "%s",
                  "eventType": "CREDIT_REQUEST_DECIDED",
                  "reference": "CR-test",
                  "clientSubject": "client-a",
                  "decision": "REFUSED",
                  "occurredAt": "%s"
                }
                """.formatted(eventId, occurredAt));

        ArgumentCaptor<CreditRequestDecisionEvent> eventCaptor =
                ArgumentCaptor.forClass(CreditRequestDecisionEvent.class);
        verify(notificationService).recordDecision(eventCaptor.capture());
        assertThat(eventCaptor.getValue().eventId()).isEqualTo(eventId);
        assertThat(eventCaptor.getValue().decision()).isEqualTo("REFUSED");

        consumer.consume("""
                {
                  "eventId": "%s",
                  "eventType": "CREDIT_REQUEST_CREATED",
                  "reference": "CR-created",
                  "clientSubject": "client-a",
                  "amount": 12500.00,
                  "duration": 24,
                  "status": "PENDING",
                  "channel": "ANGULAR",
                  "occurredAt": "%s"
                }
                """.formatted(UUID.randomUUID(), occurredAt));
        verify(notificationService, times(1)).recordDecision(
                org.mockito.ArgumentMatchers.any(CreditRequestDecisionEvent.class)
        );
    }

    @Test
    void rejectsPayloadWithoutEventType() {
        assertThatThrownBy(() -> consumer.consume("{}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("eventType");
    }
}
