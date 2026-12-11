package net.omaima.creditservice.controllers;

import jakarta.validation.constraints.NotBlank;

public record ConsumeTelegramLinkRequest(
        @NotBlank String code,
        @NotBlank String telegramChatId
) {
}
