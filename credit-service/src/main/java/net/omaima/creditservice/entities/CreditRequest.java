package net.omaima.creditservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import net.omaima.creditservice.enums.CreditRequestChannel;
import net.omaima.creditservice.enums.CreditRequestStatus;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "credit_requests")
public class CreditRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 40)
    private String reference;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private Integer duration;

    @Column(name = "client_subject", nullable = false, updatable = false, length = 255)
    private String clientSubject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CreditRequestStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CreditRequestChannel channel;

    @Column(nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decision_reason", length = 2000)
    private String decisionReason;

    protected CreditRequest() {
    }

    public CreditRequest(
            String reference,
            BigDecimal amount,
            Integer duration,
            String clientSubject,
            CreditRequestStatus status,
            CreditRequestChannel channel,
            Instant submittedAt
    ) {
        this.reference = reference;
        this.amount = amount;
        this.duration = duration;
        this.clientSubject = clientSubject;
        this.status = status;
        this.channel = channel;
        this.submittedAt = submittedAt;
    }

    public Long getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Integer getDuration() {
        return duration;
    }

    public String getClientSubject() {
        return clientSubject;
    }

    public CreditRequestStatus getStatus() {
        return status;
    }

    public CreditRequestChannel getChannel() {
        return channel;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public void decide(CreditRequestStatus decision, String reason, Instant decisionTime) {
        if (status != CreditRequestStatus.PENDING) {
            throw new IllegalStateException("Only a pending credit request can be decided.");
        }
        if (decision != CreditRequestStatus.ACCEPTED && decision != CreditRequestStatus.REFUSED) {
            throw new IllegalArgumentException("A decision must be ACCEPTED or REFUSED.");
        }
        if (decision == CreditRequestStatus.REFUSED && (reason == null || reason.isBlank())) {
            throw new IllegalArgumentException("A refusal reason is required.");
        }

        status = decision;
        decisionReason = decision == CreditRequestStatus.REFUSED ? reason.strip() : null;
        decidedAt = decisionTime;
    }
}
