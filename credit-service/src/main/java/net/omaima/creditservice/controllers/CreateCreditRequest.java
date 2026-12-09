package net.omaima.creditservice.controllers;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateCreditRequest(
        @NotNull @Positive BigDecimal amount,
        @NotNull @Positive Integer duration
) {
}
