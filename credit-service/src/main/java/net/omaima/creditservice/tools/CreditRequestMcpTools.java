package net.omaima.creditservice.tools;

import net.omaima.creditservice.entities.CreditRequest;
import net.omaima.creditservice.enums.CreditRequestChannel;
import net.omaima.creditservice.services.CreditRequestService;
import net.omaima.creditservice.services.TelegramAccountLinkService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

@Component
public class CreditRequestMcpTools {

    private final CreditRequestService creditRequestService;
    private final TelegramAccountLinkService telegramAccountLinkService;

    public CreditRequestMcpTools(
            CreditRequestService creditRequestService,
            TelegramAccountLinkService telegramAccountLinkService
    ) {
        this.creditRequestService = creditRequestService;
        this.telegramAccountLinkService = telegramAccountLinkService;
    }

    @McpTool(description = "Create a confirmed credit request for a linked Telegram chat.")
    public String createCreditRequestFromTelegram(
            @McpToolParam(description = "The Telegram chat ID from the received Telegram update") String telegramChatId,
            @McpToolParam(description = "The confirmed credit amount") BigDecimal amount,
            @McpToolParam(description = "The confirmed credit duration in months") Integer duration
    ) {
        if (telegramChatId == null || telegramChatId.isBlank()
                || amount == null || amount.signum() <= 0
                || duration == null || duration <= 0) {
            throw new IllegalArgumentException("The Telegram chat, amount, and duration must be valid.");
        }

        String clientSubject = telegramAccountLinkService.findClientSubject(telegramChatId);
        CreditRequest created = creditRequestService.create(
                amount,
                duration,
                clientSubject,
                CreditRequestChannel.TELEGRAM
        );
        return created.getReference();
    }

    @McpTool(description = "Read the status of a credit request belonging to a linked Telegram chat.")
    public String getCreditRequestStatusFromTelegram(
            @McpToolParam(description = "The Telegram chat ID from the received Telegram update") String telegramChatId,
            @McpToolParam(description = "The credit request reference to look up") String reference
    ) {
        if (telegramChatId == null || telegramChatId.isBlank()
                || reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("The Telegram chat and request reference are required.");
        }

        String clientSubject = telegramAccountLinkService.findClientSubject(telegramChatId);
        Optional<CreditRequest> request = creditRequestService.findForClient(reference, clientSubject);
        return request
                .map(found -> "Référence " + found.getReference() + " — statut : "
                        + found.getStatus().getLabel() + ".")
                .orElse("Aucune demande trouvée pour cette référence dans votre compte.");
    }
}
