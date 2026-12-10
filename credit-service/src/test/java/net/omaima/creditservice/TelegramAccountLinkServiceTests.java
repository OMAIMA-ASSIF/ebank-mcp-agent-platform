package net.omaima.creditservice;

import net.omaima.creditservice.entities.TelegramLinkCode;
import net.omaima.creditservice.repository.TelegramAccountRepository;
import net.omaima.creditservice.repository.TelegramLinkCodeRepository;
import net.omaima.creditservice.services.TelegramAccountLinkService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TelegramAccountLinkServiceTests {

    @Test
    void expiredCodeCannotLinkTelegramChat() {
        TelegramAccountRepository accounts = mock(TelegramAccountRepository.class);
        TelegramLinkCodeRepository codes = mock(TelegramLinkCodeRepository.class);
        Instant now = Instant.parse("2026-12-09T12:00:00Z");
        TelegramAccountLinkService service = new TelegramAccountLinkService(
                accounts,
                codes,
                Clock.fixed(now, ZoneOffset.UTC),
                Duration.ofMinutes(10)
        );
        when(accounts.existsById("client-a")).thenReturn(false);
        when(codes.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        TelegramAccountLinkService.LinkCode issuedCode = service.issueCode("client-a");
        ArgumentCaptor<TelegramLinkCode> storedCodeCaptor = ArgumentCaptor.forClass(TelegramLinkCode.class);
        verify(codes).save(storedCodeCaptor.capture());
        TelegramLinkCode storedCode = storedCodeCaptor.getValue();
        when(codes.findById(storedCode.getCodeHash())).thenReturn(Optional.of(new TelegramLinkCode(
                storedCode.getCodeHash(),
                "client-a",
                now.minus(Duration.ofMinutes(11)),
                now.minus(Duration.ofMinutes(1))
        )));

        assertThatThrownBy(() -> service.linkChat(issuedCode.code(), "998877"))
                .isInstanceOf(ResponseStatusException.class);
        verify(accounts, never()).save(any());
    }
}
