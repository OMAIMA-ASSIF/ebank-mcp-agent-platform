package net.omaima.creditservice.controllers;

import net.omaima.creditservice.entities.CreditRequest;
import net.omaima.creditservice.enums.CreditRequestChannel;
import net.omaima.creditservice.enums.CreditRequestStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditRequestResponse(
        String reference,
        BigDecimal amount,
        Integer duration,
        CreditRequestStatus status,
        String statusLabel,
        CreditRequestChannel channel,
        Instant submittedAt,
        Instant decidedAt,
        String decisionReason
) {
    public static CreditRequestResponse from(CreditRequest request) {
        return new CreditRequestResponse(
                request.getReference(),
                request.getAmount(),
                request.getDuration(),
                request.getStatus(),
                request.getStatus().getLabel(),
                request.getChannel(),
                request.getSubmittedAt(),
                request.getDecidedAt(),
                request.getDecisionReason()
        );
    }
}
