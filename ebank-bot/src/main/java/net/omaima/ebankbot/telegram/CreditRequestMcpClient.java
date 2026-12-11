package net.omaima.ebankbot.telegram;

import net.omaima.ebankbot.security.KeycloakClientCredentialsTokenProvider;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

@Component
public class CreditRequestMcpClient {

    private final String mcpUrl;
    private final KeycloakClientCredentialsTokenProvider tokenProvider;
    private volatile McpSyncClient client;

    public CreditRequestMcpClient(
            KeycloakClientCredentialsTokenProvider tokenProvider,
            @Value("${credit-service.mcp-url:http://localhost:8059/mcp}") String mcpUrl
    ) {
        this.mcpUrl = mcpUrl;
        this.tokenProvider = tokenProvider;
    }

    public String createConfirmedRequest(long telegramChatId, BigDecimal amount, int duration) {
        return callTool(
                "createCreditRequestFromTelegram",
                Map.of(
                        "telegramChatId", String.valueOf(telegramChatId),
                        "amount", amount,
                        "duration", duration
                )
        );
    }

    public String getCreditRequestStatus(long telegramChatId, String reference) {
        return callTool(
                "getCreditRequestStatusFromTelegram",
                Map.of(
                        "telegramChatId", String.valueOf(telegramChatId),
                        "reference", reference
                )
        );
    }

    private String callTool(String toolName, Map<String, Object> arguments) {
        McpSchema.CallToolResult result = client().callTool(new McpSchema.CallToolRequest(toolName, arguments));
        if (Boolean.TRUE.equals(result.isError())) {
            throw new IllegalStateException("The credit service rejected the Telegram tool call.");
        }
        return result.content().stream()
                .filter(McpSchema.TextContent.class::isInstance)
                .map(McpSchema.TextContent.class::cast)
                .map(McpSchema.TextContent::text)
                .filter(text -> !text.isBlank())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("The credit service returned no text result."));
    }

    private McpSyncClient client() {
        McpSyncClient existingClient = client;
        if (existingClient != null) {
            return existingClient;
        }
        synchronized (this) {
            if (client == null) {
                McpSyncClient newClient = McpClient.sync(
                                HttpClientStreamableHttpTransport.builder(mcpUrl)
                                        .httpRequestCustomizer((builder, method, endpoint, body, context) ->
                                                builder.header("Authorization",
                                                        "Bearer " + tokenProvider.getAccessToken()))
                                        .build()
                        )
                        .requestTimeout(Duration.ofSeconds(15))
                        .build();
                try {
                    newClient.initialize();
                    client = newClient;
                } catch (RuntimeException exception) {
                    newClient.close();
                    throw exception;
                }
            }
            return client;
        }
    }

    @PreDestroy
    public void close() {
        McpSyncClient currentClient = client;
        if (currentClient != null) {
            currentClient.close();
        }
    }
}
