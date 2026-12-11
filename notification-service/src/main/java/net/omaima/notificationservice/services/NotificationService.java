package net.omaima.notificationservice.services;

import net.omaima.notificationservice.entities.CreditRequestNotification;
import net.omaima.notificationservice.events.CreditRequestDecisionEvent;
import net.omaima.notificationservice.repositories.CreditRequestNotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class NotificationService {

    private static final String DECISION_EVENT_TYPE = "CREDIT_REQUEST_DECIDED";
    private static final Set<String> DECISIONS = Set.of("ACCEPTED", "REFUSED");

    private final CreditRequestNotificationRepository repository;

    public NotificationService(CreditRequestNotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public boolean recordDecision(CreditRequestDecisionEvent event) {
        if (!DECISION_EVENT_TYPE.equals(event.eventType())) {
            return false;
        }
        if (event.eventId() == null
                || event.clientSubject() == null || event.clientSubject().isBlank()
                || event.reference() == null || event.reference().isBlank()
                || event.occurredAt() == null
                || event.decision() == null || !DECISIONS.contains(event.decision())) {
            throw new IllegalStateException("Credit decision event is missing required fields.");
        }
        if (repository.existsById(event.eventId())) {
            return false;
        }

        repository.save(CreditRequestNotification.from(event));
        return true;
    }

    @Transactional(readOnly = true)
    public List<CreditRequestNotification> findAllForClient(String clientSubject) {
        return repository.findAllByClientSubjectOrderByOccurredAtDesc(clientSubject);
    }
}
