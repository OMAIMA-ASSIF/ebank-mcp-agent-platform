package net.omaima.creditservice.services;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreditRequestStatistics(
        LocalDate from,
        LocalDate to,
        long pendingCount,
        long acceptedCount,
        long refusedCount,
        BigDecimal averageDecisionTimeSeconds
) {
}
