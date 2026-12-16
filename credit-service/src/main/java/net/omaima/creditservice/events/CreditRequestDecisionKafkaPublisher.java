package net.omaima.creditservice.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.CompletionException;

@Component
public class CreditRequestDecisionKafkaPublisher {

    private static final Logger logger = LoggerFactory.getLogger(CreditRequestDecisionKafkaPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public CreditRequestDecisionKafkaPublisher(
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.credit-events-topic}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(CreditRequestDecisionEvent event) {
        kafkaTemplate.send(topic, event.reference(), event)
                .whenComplete((result, error) -> {
                    if (error != null) {
                        Throwable cause = error instanceof CompletionException && error.getCause() != null
                                ? error.getCause()
                                : error;
                        logger.error(
                                "Failed to publish credit request decision event {} for reference {}",
                                event.eventId(),
                                event.reference(),
                                cause
                        );
                    }
                });
    }
}
