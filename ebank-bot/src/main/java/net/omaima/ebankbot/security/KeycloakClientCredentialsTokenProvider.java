package net.omaima.ebankbot.security;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;

@Component
public class KeycloakClientCredentialsTokenProvider {

    private final RestClient restClient;
    private final String tokenEndpoint;
    private final String clientId;
    private final String clientSecret;

    private String accessToken;
    private Instant expiresAt = Instant.EPOCH;

    public KeycloakClientCredentialsTokenProvider(
            RestClient.Builder restClientBuilder,
            @Value("${security.keycloak.issuer-uri:http://localhost:8080/realms/ebank}") String issuerUri,
            @Value("${security.keycloak.bot-client-id:ebank-bot}") String clientId,
            @Value("${security.keycloak.bot-client-secret:}") String clientSecret
    ) {
        this.restClient = restClientBuilder.build();
        this.tokenEndpoint = issuerUri.replaceAll("/+$", "") + "/protocol/openid-connect/token";
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized String getAccessToken() {
        if (accessToken != null && Instant.now().isBefore(expiresAt)) {
            return accessToken;
        }
        if (clientSecret.isBlank()) {
            throw new IllegalStateException(
                    "Configure KEYCLOAK_BOT_CLIENT_SECRET before calling the credit service."
            );
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        TokenResponse response = restClient.post()
                .uri(tokenEndpoint)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(TokenResponse.class);

        if (response == null || response.accessToken() == null || response.accessToken().isBlank()
                || response.expiresIn() <= 0) {
            throw new IllegalStateException("Keycloak returned an invalid client-credentials token response.");
        }

        accessToken = response.accessToken();
        expiresAt = Instant.now().plusSeconds(Math.max(1, response.expiresIn() - 30));
        return accessToken;
    }

    private record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("expires_in") long expiresIn
    ) {
    }
}
