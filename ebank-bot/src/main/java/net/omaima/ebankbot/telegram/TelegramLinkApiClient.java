package net.omaima.ebankbot.telegram;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TelegramLinkApiClient {

    private final RestClient restClient;

    public TelegramLinkApiClient(
            RestClient.Builder restClientBuilder,
            @Value("${credit-service.rest-url:http://localhost:8059}") String creditServiceUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(creditServiceUrl).build();
    }

    public void consumeLinkCode(String code, long telegramChatId) {
        restClient.post()
                .uri("/credit-requests/telegram-link/consume")
                .body(new ConsumeTelegramLinkRequest(code, String.valueOf(telegramChatId)))
                .retrieve()
                .toBodilessEntity();
    }

    private record ConsumeTelegramLinkRequest(String code, String telegramChatId) {
    }
}
