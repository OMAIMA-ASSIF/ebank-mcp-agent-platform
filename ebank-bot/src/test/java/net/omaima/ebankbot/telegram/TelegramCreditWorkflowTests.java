package net.omaima.ebankbot.telegram;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class TelegramCreditWorkflowTests {

    private final TelegramCreditWorkflow workflow = new TelegramCreditWorkflow(
            Clock.fixed(Instant.parse("2026-12-09T12:00:00Z"), ZoneOffset.UTC)
    );

    @Test
    void onlyCreatesSubmissionAfterExplicitConfirmation() {
        assertThat(workflow.handle(123L, "/credit").submission()).isNull();
        assertThat(workflow.handle(123L, "12500,50").submission()).isNull();
        assertThat(workflow.handle(123L, "24").submission()).isNull();

        TelegramCreditWorkflow.Outcome result = workflow.handle(123L, "CONFIRMER");

        assertThat(result.submission()).isEqualTo(
                new TelegramCreditWorkflow.Submission(new java.math.BigDecimal("12500.50"), 24)
        );
    }

    @Test
    void invalidInputAndCancellationNeverCreateASubmission() {
        assertThat(workflow.handle(456L, "/credit").submission()).isNull();
        assertThat(workflow.handle(456L, "-100").submission()).isNull();
        assertThat(workflow.handle(456L, "100").submission()).isNull();
        assertThat(workflow.handle(456L, "1.5").submission()).isNull();

        assertThat(workflow.handle(456L, "ANNULER").submission()).isNull();
        assertThat(workflow.handle(456L, "CONFIRMER").handled()).isFalse();
    }

    @Test
    void expiresUnconfirmedConversation() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-09T12:00:00Z"));
        TelegramCreditWorkflow expiringWorkflow = new TelegramCreditWorkflow(clock);
        expiringWorkflow.handle(789L, "/credit");
        clock.advance(Duration.ofMinutes(11));

        TelegramCreditWorkflow.Outcome result = expiringWorkflow.handle(789L, "CONFIRMER");

        assertThat(result.submission()).isNull();
        assertThat(result.reply()).contains("a expiré");
    }

    private static final class MutableClock extends Clock {

        private Instant currentInstant;

        private MutableClock(Instant currentInstant) {
            this.currentInstant = currentInstant;
        }

        private void advance(Duration duration) {
            currentInstant = currentInstant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return currentInstant;
        }
    }
}
