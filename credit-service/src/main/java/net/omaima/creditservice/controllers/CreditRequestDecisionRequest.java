package net.omaima.creditservice.controllers;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.omaima.creditservice.enums.CreditRequestStatus;

public record CreditRequestDecisionRequest(
        @NotNull CreditRequestStatus decision,
        @Size(max = 2000)
        String reason
) {
}
