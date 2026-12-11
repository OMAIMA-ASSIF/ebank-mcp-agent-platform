package net.omaima.creditservice.controllers;

import java.time.Instant;

public record TelegramLinkCodeResponse(String code, Instant expiresAt) {
}
