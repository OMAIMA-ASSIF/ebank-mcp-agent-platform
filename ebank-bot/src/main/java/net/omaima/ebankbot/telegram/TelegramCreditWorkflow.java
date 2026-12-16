package net.omaima.ebankbot.telegram;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class TelegramCreditWorkflow {

    private static final Duration CONVERSATION_TTL = Duration.ofMinutes(10);

    private final ConcurrentMap<Long, PendingRequest> pendingRequests = new ConcurrentHashMap<>();
    private final Clock clock;

    public TelegramCreditWorkflow() {
        this(Clock.systemUTC());
    }

    public TelegramCreditWorkflow(Clock clock) {
        this.clock = clock;
    }

    public synchronized Outcome handle(long chatId, String message) {
        if (message == null || message.isBlank()) {
            return Outcome.ignored();
        }

        String text = message.strip();
        String command = text.split("\\s+", 2)[0].split("@", 2)[0];
        if (command.equalsIgnoreCase("/credit")) {
            pendingRequests.put(chatId, new PendingRequest(
                    Stage.AMOUNT,
                    null,
                    null,
                    Instant.now(clock).plus(CONVERSATION_TTL)
            ));
            return Outcome.reply("Quel montant souhaitez-vous emprunter ?");
        }

        PendingRequest pending = pendingRequests.get(chatId);
        if (pending == null) {
            return Outcome.ignored();
        }
        if (!pending.expiresAt().isAfter(Instant.now(clock))) {
            pendingRequests.remove(chatId, pending);
            return Outcome.reply("La demande a expiré sans être créée. Envoyez /credit pour recommencer.");
        }

        String normalized = text.toUpperCase(Locale.ROOT);
        if (normalized.equals("ANNULER") || normalized.equals("NON")) {
            pendingRequests.remove(chatId, pending);
            return Outcome.reply("Demande annulée. Aucune demande de crédit n’a été créée.");
        }

        return switch (pending.stage()) {
            case AMOUNT -> readAmount(chatId, pending, text);
            case DURATION -> readDuration(chatId, pending, text);
            case CONFIRMATION -> confirm(chatId, pending, normalized);
        };
    }

    private Outcome readAmount(long chatId, PendingRequest pending, String text) {
        try {
            BigDecimal amount = new BigDecimal(text.replace(',', '.'));
            if (amount.signum() <= 0) {
                return Outcome.reply("Le montant doit être supérieur à zéro. Saisissez le montant souhaité.");
            }
            pendingRequests.replace(chatId, pending, new PendingRequest(
                    Stage.DURATION,
                    amount,
                    null,
                    pending.expiresAt()
            ));
            return Outcome.reply("Sur combien de mois souhaitez-vous rembourser ce crédit ?");
        } catch (NumberFormatException exception) {
            return Outcome.reply("Montant invalide. Saisissez un montant numérique supérieur à zéro.");
        }
    }

    private Outcome readDuration(long chatId, PendingRequest pending, String text) {
        try {
            int duration = Integer.parseInt(text);
            if (duration <= 0) {
                return Outcome.reply("La durée doit être un nombre entier supérieur à zéro. Saisissez la durée en mois.");
            }
            PendingRequest confirmation = new PendingRequest(
                    Stage.CONFIRMATION,
                    pending.amount(),
                    duration,
                    pending.expiresAt()
            );
            pendingRequests.replace(chatId, pending, confirmation);
            return Outcome.reply("Récapitulatif : " + pending.amount().toPlainString()
                    + " € sur " + duration + " mois. Répondez CONFIRMER pour créer la demande, ou ANNULER.");
        } catch (NumberFormatException exception) {
            return Outcome.reply("Durée invalide. Saisissez un nombre entier de mois.");
        }
    }

    private Outcome confirm(long chatId, PendingRequest pending, String text) {
        if (!text.equals("CONFIRMER") && !text.equals("OUI")) {
            return Outcome.reply("Pour créer la demande, répondez CONFIRMER. Pour l’abandonner, répondez ANNULER.");
        }
        pendingRequests.remove(chatId, pending);
        return Outcome.submit(new Submission(pending.amount(), pending.duration()));
    }

    private enum Stage {
        AMOUNT,
        DURATION,
        CONFIRMATION
    }

    private record PendingRequest(Stage stage, BigDecimal amount, Integer duration, Instant expiresAt) {
    }

    public record Submission(BigDecimal amount, Integer duration) {
    }

    public record Outcome(boolean handled, String reply, Submission submission) {

        private static Outcome ignored() {
            return new Outcome(false, null, null);
        }

        private static Outcome reply(String message) {
            return new Outcome(true, message, null);
        }

        private static Outcome submit(Submission submission) {
            return new Outcome(true, null, submission);
        }
    }
}
