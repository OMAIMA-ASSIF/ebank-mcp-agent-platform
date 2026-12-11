package net.omaima.notificationservice.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.omaima.notificationservice.services.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class CreditRequestEventConsumer {

    private static final String DECISION_EVENT_TYPE = "CREDIT_REQUEST_DECIDED";

    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    public CreditRequestEventConsumer(
            ObjectMapper objectMapper,
            NotificationService notificationService
    ) {
        this.objectMapper = objectMapper;
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${app.kafka.credit-events-topic}")
    public void consume(String payload) {
        try {
            if (payload == null || payload.isBlank()) {
                throw new IllegalStateException("Credit event payload must not be empty.");
            }
            JsonNode root = objectMapper.readTree(payload);
            if (root == null || !root.isObject()) {
                throw new IllegalStateException("Credit event must be a JSON object.");
            }
            JsonNode eventType = root.get("eventType");
            if (eventType == null || !eventType.isTextual()) {
                throw new IllegalStateException("Credit event must include a textual eventType.");
            }
            if (!DECISION_EVENT_TYPE.equals(eventType.asText())) {
                return;
            }

            notificationService.recordDecision(
                    objectMapper.treeToValue(root, CreditRequestDecisionEvent.class)
            );
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not deserialize credit decision event.", exception);
        }
    }
}
