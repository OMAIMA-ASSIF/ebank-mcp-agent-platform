package net.omaima.ebankbot.telegram;

import net.omaima.ebankbot.security.KeycloakClientCredentialsTokenProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TelegramLinkApiClient {

    private final RestClient restClient;
    private final KeycloakClientCredentialsTokenProvider tokenProvider;

    public TelegramLinkApiClient(
            RestClient.Builder restClientBuilder,
            KeycloakClientCredentialsTokenProvider tokenProvider,
            @Value("${credit-service.rest-url:http://localhost:8059}") String creditServiceUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(creditServiceUrl).build();
        this.tokenProvider = tokenProvider;
    }

    public void consumeLinkCode(String code, long telegramChatId) {
        restClient.post()
                .uri("/credit-requests/telegram-link/consume")
                .headers(headers -> headers.setBearerAuth(tokenProvider.getAccessToken()))
                .body(new ConsumeTelegramLinkRequest(code, String.valueOf(telegramChatId)))
                .retrieve()
                .toBodilessEntity();
    }

    private record ConsumeTelegramLinkRequest(String code, String telegramChatId) {
    }
}
