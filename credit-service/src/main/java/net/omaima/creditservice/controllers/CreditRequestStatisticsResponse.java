package net.omaima.creditservice.controllers;

import net.omaima.creditservice.services.CreditRequestStatistics;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreditRequestStatisticsResponse(
        LocalDate from,
        LocalDate to,
        long pendingCount,
        long acceptedCount,
        long refusedCount,
        BigDecimal averageDecisionTimeSeconds
) {
    public static CreditRequestStatisticsResponse from(CreditRequestStatistics statistics) {
        return new CreditRequestStatisticsResponse(
                statistics.from(),
                statistics.to(),
                statistics.pendingCount(),
                statistics.acceptedCount(),
                statistics.refusedCount(),
                statistics.averageDecisionTimeSeconds()
        );
    }
}
