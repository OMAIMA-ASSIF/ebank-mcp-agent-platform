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
public class CreditRequestCreatedKafkaPublisher {

    private static final Logger logger = LoggerFactory.getLogger(CreditRequestCreatedKafkaPublisher.class);

    private final KafkaTemplate<String, CreditRequestCreatedEvent> kafkaTemplate;
    private final String topic;

    public CreditRequestCreatedKafkaPublisher(
            KafkaTemplate<String, CreditRequestCreatedEvent> kafkaTemplate,
            @Value("${app.kafka.credit-events-topic}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(CreditRequestCreatedEvent event) {
        kafkaTemplate.send(topic, event.reference(), event)
                .whenComplete((result, error) -> {
                    if (error != null) {
                        Throwable cause = error instanceof CompletionException && error.getCause() != null
                                ? error.getCause()
                                : error;
                        logger.error(
                                "Failed to publish credit request event {} for reference {}",
                                event.eventId(),
                                event.reference(),
                                cause
                        );
                    }
                });
    }
}
