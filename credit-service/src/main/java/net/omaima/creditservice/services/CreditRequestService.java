package net.omaima.creditservice.services;

import net.omaima.creditservice.entities.CreditRequest;
import net.omaima.creditservice.enums.CreditRequestChannel;
import net.omaima.creditservice.enums.CreditRequestStatus;
import net.omaima.creditservice.events.CreditRequestCreatedEvent;
import net.omaima.creditservice.repository.CreditRequestRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CreditRequestService {

    private final CreditRequestRepository repository;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;

    public CreditRequestService(
            CreditRequestRepository repository,
            Clock clock,
            ApplicationEventPublisher eventPublisher
    ) {
        this.repository = repository;
        this.clock = clock;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public CreditRequest create(
            BigDecimal amount,
            Integer duration,
            String clientSubject,
            CreditRequestChannel channel
    ) {
        CreditRequest request = new CreditRequest(
                "CR-" + UUID.randomUUID(),
                amount,
                duration,
                clientSubject,
                CreditRequestStatus.PENDING,
                channel,
                Instant.now(clock)
        );
        CreditRequest savedRequest = repository.save(request);
        eventPublisher.publishEvent(CreditRequestCreatedEvent.from(savedRequest));
        return savedRequest;
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> findAllForClient(String clientSubject) {
        return repository.findAllByClientSubjectOrderBySubmittedAtDesc(clientSubject);
    }

    @Transactional(readOnly = true)
    public Optional<CreditRequest> findForClient(String reference, String clientSubject) {
        return repository.findByReferenceAndClientSubject(reference, clientSubject);
    }
}
