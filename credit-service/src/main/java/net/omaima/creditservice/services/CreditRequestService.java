package net.omaima.creditservice.services;

import net.omaima.creditservice.entities.CreditRequest;
import net.omaima.creditservice.enums.CreditRequestChannel;
import net.omaima.creditservice.enums.CreditRequestStatus;
import net.omaima.creditservice.events.CreditRequestCreatedEvent;
import net.omaima.creditservice.events.CreditRequestDecisionEvent;
import net.omaima.creditservice.repository.CreditRequestRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.math.RoundingMode;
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

    @Transactional(readOnly = true)
    public List<CreditRequest> findAllForAdvisor() {
        return repository.findAllByOrderBySubmittedAtDesc();
    }

    @Transactional
    public CreditRequest decide(String reference, CreditRequestStatus decision, String reason) {
        CreditRequest request = repository.findByReferenceForUpdate(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (request.getStatus() != CreditRequestStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The request has already been decided.");
        }
        if (decision != CreditRequestStatus.ACCEPTED && decision != CreditRequestStatus.REFUSED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The decision must be ACCEPTED or REFUSED."
            );
        }
        if (decision == CreditRequestStatus.REFUSED && (reason == null || reason.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A refusal reason is required.");
        }

        request.decide(decision, reason, Instant.now(clock));
        CreditRequest savedRequest = repository.save(request);
        eventPublisher.publishEvent(CreditRequestDecisionEvent.from(savedRequest));
        return savedRequest;
    }

    @Transactional(readOnly = true)
    public CreditRequestStatistics getStatistics(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Both dates are required and 'from' must not be after 'to'."
            );
        }

        Instant startInclusive = from.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant endExclusive = to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        List<CreditRequest> requests =
                repository.findAllBySubmittedAtGreaterThanEqualAndSubmittedAtLessThan(
                        startInclusive,
                        endExclusive
                );

        long pendingCount = requests.stream()
                .filter(request -> request.getStatus() == CreditRequestStatus.PENDING)
                .count();
        long acceptedCount = requests.stream()
                .filter(request -> request.getStatus() == CreditRequestStatus.ACCEPTED)
                .count();
        long refusedCount = requests.stream()
                .filter(request -> request.getStatus() == CreditRequestStatus.REFUSED)
                .count();
        List<CreditRequest> decidedRequests = requests.stream()
                .filter(request -> request.getDecidedAt() != null)
                .toList();
        BigDecimal averageDecisionTimeSeconds = decidedRequests.isEmpty()
                ? BigDecimal.ZERO.setScale(2)
                : decidedRequests.stream()
                        .map(request -> BigDecimal.valueOf(Duration.between(
                                request.getSubmittedAt(),
                                request.getDecidedAt()
                        ).toMillis()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(
                                BigDecimal.valueOf(decidedRequests.size()).multiply(BigDecimal.valueOf(1000)),
                                2,
                                RoundingMode.HALF_UP
                        );

        return new CreditRequestStatistics(
                from,
                to,
                pendingCount,
                acceptedCount,
                refusedCount,
                averageDecisionTimeSeconds
        );
    }
}
