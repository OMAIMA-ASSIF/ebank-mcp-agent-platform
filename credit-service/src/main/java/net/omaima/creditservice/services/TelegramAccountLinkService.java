package net.omaima.creditservice.services;

import net.omaima.creditservice.entities.TelegramAccount;
import net.omaima.creditservice.entities.TelegramLinkCode;
import net.omaima.creditservice.repository.TelegramAccountRepository;
import net.omaima.creditservice.repository.TelegramLinkCodeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
public class TelegramAccountLinkService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final TelegramAccountRepository accountRepository;
    private final TelegramLinkCodeRepository codeRepository;
    private final Clock clock;
    private final Duration codeTtl;

    public TelegramAccountLinkService(
            TelegramAccountRepository accountRepository,
            TelegramLinkCodeRepository codeRepository,
            Clock clock,
            @Value("${app.telegram-link.code-ttl:PT10M}") Duration codeTtl
    ) {
        this.accountRepository = accountRepository;
        this.codeRepository = codeRepository;
        this.clock = clock;
        this.codeTtl = codeTtl;
    }

    @Transactional
    public LinkCode issueCode(String clientSubject) {
        if (accountRepository.existsById(clientSubject)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un compte Telegram est déjà lié.");
        }

        codeRepository.deleteAllByClientSubject(clientSubject);
        String rawCode = generateCode();
        Instant createdAt = Instant.now(clock);
        Instant expiresAt = createdAt.plus(codeTtl);
        codeRepository.save(new TelegramLinkCode(
                hashCode(rawCode),
                clientSubject,
                createdAt,
                expiresAt
        ));
        return new LinkCode(rawCode, expiresAt);
    }

    @Transactional
    public void linkChat(String rawCode, String telegramChatId) {
        if (rawCode == null || rawCode.isBlank() || telegramChatId == null || telegramChatId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Code ou identifiant Telegram invalide.");
        }

        TelegramLinkCode code = codeRepository.findById(hashCode(rawCode))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Code de liaison invalide ou expiré."
                ));
        if (!code.getExpiresAt().isAfter(Instant.now(clock))) {
            codeRepository.delete(code);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Code de liaison invalide ou expiré.");
        }
        if (accountRepository.existsById(code.getClientSubject())
                || accountRepository.existsByTelegramChatId(telegramChatId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce compte Telegram est déjà associé.");
        }

        accountRepository.save(new TelegramAccount(
                code.getClientSubject(),
                telegramChatId,
                Instant.now(clock)
        ));
        codeRepository.delete(code);
    }

    @Transactional(readOnly = true)
    public String findClientSubject(String telegramChatId) {
        return accountRepository.findByTelegramChatId(telegramChatId)
                .map(TelegramAccount::getClientSubject)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Ce compte Telegram n'est pas associé à un compte E-Bank."
                ));
    }

    private String generateCode() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashCode(String rawCode) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawCode.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    public record LinkCode(String code, Instant expiresAt) {
    }
}
