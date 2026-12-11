package net.omaima.creditservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.omaima.creditservice.entities.CreditRequest;
import net.omaima.creditservice.entities.TelegramAccount;
import net.omaima.creditservice.enums.CreditRequestStatus;
import net.omaima.creditservice.enums.CreditRequestChannel;
import net.omaima.creditservice.events.CreditRequestCreatedEvent;
import net.omaima.creditservice.events.CreditRequestDecisionEvent;
import net.omaima.creditservice.repository.CreditRequestRepository;
import net.omaima.creditservice.repository.TelegramAccountRepository;
import net.omaima.creditservice.repository.TelegramLinkCodeRepository;
import net.omaima.creditservice.tools.CreditRequestMcpTools;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.BadJwtException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8080/realms/ebank/protocol/openid-connect/certs"
})
@AutoConfigureMockMvc
class CreditRequestControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CreditRequestRepository repository;

    @Autowired
    private TelegramAccountRepository telegramAccountRepository;

    @Autowired
    private TelegramLinkCodeRepository telegramLinkCodeRepository;

    @Autowired
    private CreditRequestMcpTools creditRequestMcpTools;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void clearRequests() {
        repository.deleteAll();
        telegramAccountRepository.deleteAll();
        telegramLinkCodeRepository.deleteAll();
        when(kafkaTemplate.send(
                anyString(),
                anyString(),
                any(CreditRequestCreatedEvent.class)
        )).thenReturn(CompletableFuture.completedFuture(null));
    }

    @Test
    void createStoresRequestWithGeneratedReferenceAndPendingStatus() throws Exception {
        mockMvc.perform(post("/credit-requests")
                        .with(clientToken("client-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 12500.00, "duration": 24}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.reference").isNotEmpty())
                .andExpect(jsonPath("$.amount").value(12500.00))
                .andExpect(jsonPath("$.duration").value(24))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.statusLabel").value("En attente"))
                .andExpect(jsonPath("$.channel").value("ANGULAR"));

        assertThat(repository.findAll()).singleElement().satisfies(request -> {
            assertThat(request.getReference()).startsWith("CR-");
            assertThat(request.getClientSubject()).isEqualTo("client-a");
            assertThat(request.getStatus()).isEqualTo(CreditRequestStatus.PENDING);
            assertThat(request.getSubmittedAt()).isBeforeOrEqualTo(Instant.now());
        });

        ArgumentCaptor<String> referenceCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<CreditRequestCreatedEvent> eventCaptor =
                ArgumentCaptor.forClass(CreditRequestCreatedEvent.class);
        verify(kafkaTemplate).send(eq("credit-request-events"), referenceCaptor.capture(), eventCaptor.capture());
        assertThat(eventCaptor.getValue().eventId()).isNotNull();
        assertThat(eventCaptor.getValue().eventType()).isEqualTo("CREDIT_REQUEST_CREATED");
        assertThat(eventCaptor.getValue().reference()).isEqualTo(referenceCaptor.getValue());
        assertThat(eventCaptor.getValue().clientSubject()).isEqualTo("client-a");
    }

    @Test
    void rejectsCreationWithoutAuthenticatedPrincipal() throws Exception {
        mockMvc.perform(post("/credit-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 12500.00, "duration": 24}
                                """))
                .andExpect(status().isUnauthorized());

        assertThat(repository.count()).isZero();
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void rejectsInvalidBearerToken() throws Exception {
        when(jwtDecoder.decode("invalid"))
                .thenThrow(new BadJwtException("Invalid access token."));

        mockMvc.perform(get("/credit-requests/mine")
                        .header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsNonPositiveAmountAndDuration() throws Exception {
        mockMvc.perform(post("/credit-requests")
                        .with(clientToken("client-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount": 0, "duration": -1}
                                """))
                .andExpect(status().isBadRequest());

        assertThat(repository.count()).isZero();
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void assignsUniqueEventIdAndUsesRequestReferenceAsKafkaKey() throws Exception {
        String requestBody = """
                {"amount": 12500.00, "duration": 24}
                """;

        mockMvc.perform(post("/credit-requests")
                        .with(clientToken("client-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/credit-requests")
                        .with(clientToken("client-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        ArgumentCaptor<String> referenceCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<CreditRequestCreatedEvent> eventCaptor =
                ArgumentCaptor.forClass(CreditRequestCreatedEvent.class);
        verify(kafkaTemplate, times(2)).send(
                eq("credit-request-events"),
                referenceCaptor.capture(),
                eventCaptor.capture()
        );

        assertThat(eventCaptor.getAllValues())
                .extracting(CreditRequestCreatedEvent::eventId)
                .doesNotHaveDuplicates();
        assertThat(eventCaptor.getAllValues())
                .extracting(CreditRequestCreatedEvent::reference)
                .containsExactlyElementsOf(referenceCaptor.getAllValues());
    }

    @Test
    void clientCanOnlyReadOwnRequests() throws Exception {
        CreditRequest request = repository.save(new CreditRequest(
                "CR-test-reference",
                new BigDecimal("12500.00"),
                24,
                "client-a",
                CreditRequestStatus.PENDING,
                CreditRequestChannel.ANGULAR,
                Instant.now()
        ));

        mockMvc.perform(get("/credit-requests/mine").with(clientToken("client-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reference").value(request.getReference()));

        mockMvc.perform(get("/credit-requests/" + request.getReference())
                        .with(clientToken("client-b")))
                .andExpect(status().isNotFound());
    }

    @Test
    void telegramLinkCodeIsHashedConsumedOnceAndBindsTheActualChat() throws Exception {
        String response = mockMvc.perform(post("/credit-requests/telegram-link")
                        .with(clientToken("client-telegram")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String code = objectMapper.readTree(response).get("code").asText();

        assertThat(code).isNotBlank();
        assertThat(telegramLinkCodeRepository.findAll())
                .singleElement()
                .satisfies(storedCode -> assertThat(storedCode.getCodeHash()).isNotEqualTo(code));

        mockMvc.perform(post("/credit-requests/telegram-link/consume")
                        .with(botToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("code", code, "telegramChatId", "998877")
                        )))
                .andExpect(status().isNoContent());

        assertThat(telegramAccountRepository.findByTelegramChatId("998877"))
                .get()
                .extracting(TelegramAccount::getClientSubject)
                .isEqualTo("client-telegram");

        mockMvc.perform(post("/credit-requests/telegram-link/consume")
                        .with(botToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("code", code, "telegramChatId", "998877")
                        )))
                .andExpect(status().isBadRequest());
    }

    @Test
    void telegramMcpToolCreatesRequestsOnlyForLinkedChat() {
        telegramAccountRepository.save(new TelegramAccount("client-telegram", "998877", Instant.now()));

        String reference = creditRequestMcpTools.createCreditRequestFromTelegram(
                "998877",
                new BigDecimal("12500.00"),
                24
        );

        assertThat(repository.findByReferenceAndClientSubject(reference, "client-telegram"))
                .get()
                .satisfies(request -> assertThat(request.getChannel()).isEqualTo(CreditRequestChannel.TELEGRAM));

        assertThatThrownBy(() -> creditRequestMcpTools.createCreditRequestFromTelegram(
                "another-chat",
                new BigDecimal("12500.00"),
                24
        )).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void telegramStatusToolOnlyRevealsRequestsOwnedByTheLinkedClient() {
        telegramAccountRepository.save(new TelegramAccount("client-a", "chat-a", Instant.now()));
        telegramAccountRepository.save(new TelegramAccount("client-b", "chat-b", Instant.now()));
        CreditRequest request = repository.save(new CreditRequest(
                "CR-private-reference",
                new BigDecimal("12500.00"),
                24,
                "client-a",
                CreditRequestStatus.ACCEPTED,
                CreditRequestChannel.TELEGRAM,
                Instant.now()
        ));

        assertThat(creditRequestMcpTools.getCreditRequestStatusFromTelegram(
                "chat-a",
                request.getReference()
        )).contains("CR-private-reference", "Acceptée");

        assertThat(creditRequestMcpTools.getCreditRequestStatusFromTelegram(
                "chat-b",
                request.getReference()
        )).isEqualTo("Aucune demande trouvée pour cette référence dans votre compte.");
    }

    @Test
    void clientRoleIsRequiredForCreditRequestEndpoints() throws Exception {
        mockMvc.perform(get("/credit-requests/mine"))
        .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/credit-requests/mine").with(jwt()
                .authorities(new SimpleGrantedAuthority("ROLE_Conseiller"))
                .jwt(token -> token
                .claim("sub", "advisor-a")
                .claim("realm_access", java.util.Map.of(
                        "roles", java.util.List.of("Conseiller")
                )))))
        .andExpect(status().isForbidden());
    }

    @Test
    void telegramBotRoleIsRequiredForLinkConsumptionAndMcp() throws Exception {
        String requestBody = """
        {"code": "invalid-code", "telegramChatId": "998877"}
        """;

        mockMvc.perform(post("/credit-requests/telegram-link/consume")
                .with(clientToken("client-a"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
        .andExpect(status().isForbidden());

        mockMvc.perform(get("/mcp").with(clientToken("client-a")))
        .andExpect(status().isForbidden());
    }

    @Test
    void advisorCanAcceptRequestAndDecisionIsImmutable() throws Exception {
        CreditRequest request = saveRequest(
                "CR-advisor-accept",
                "client-a",
                CreditRequestStatus.PENDING,
                Instant.parse("2026-03-01T10:00:00Z")
        );

        mockMvc.perform(post("/advisor/credit-requests/{reference}/decision", request.getReference())
                        .with(advisorToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"ACCEPTED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.decidedAt").isNotEmpty())
                .andExpect(jsonPath("$.decisionReason").doesNotExist());

        CreditRequest saved = repository.findByReferenceAndClientSubject(
                request.getReference(),
                "client-a"
        ).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(CreditRequestStatus.ACCEPTED);
        assertThat(saved.getDecidedAt()).isNotNull();
        ArgumentCaptor<CreditRequestDecisionEvent> decisionEventCaptor =
                ArgumentCaptor.forClass(CreditRequestDecisionEvent.class);
        verify(kafkaTemplate).send(
                eq("credit-request-events"),
                eq(request.getReference()),
                decisionEventCaptor.capture()
        );
        assertThat(decisionEventCaptor.getValue().eventId()).isNotNull();
        assertThat(decisionEventCaptor.getValue().eventType()).isEqualTo("CREDIT_REQUEST_DECIDED");
        assertThat(decisionEventCaptor.getValue().reference()).isEqualTo(request.getReference());
        assertThat(decisionEventCaptor.getValue().clientSubject()).isEqualTo("client-a");
        assertThat(decisionEventCaptor.getValue().decision()).isEqualTo("ACCEPTED");
        assertThat(Duration.between(
                decisionEventCaptor.getValue().occurredAt(),
                saved.getDecidedAt()
        ).abs().toNanos()).isLessThan(1_000_000L);

        mockMvc.perform(post("/advisor/credit-requests/{reference}/decision", request.getReference())
                        .with(advisorToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"REFUSED","reason":"Deuxième décision"}
                                """))
                .andExpect(status().isConflict());
        verify(kafkaTemplate, times(1)).send(
                eq("credit-request-events"),
                eq(request.getReference()),
                any(CreditRequestDecisionEvent.class)
        );
    }

    @Test
    void refusalRequiresReasonAndStoresIt() throws Exception {
        CreditRequest request = saveRequest(
                "CR-advisor-refuse",
                "client-a",
                CreditRequestStatus.PENDING,
                Instant.parse("2026-03-02T10:00:00Z")
        );

        mockMvc.perform(post("/advisor/credit-requests/{reference}/decision", request.getReference())
                        .with(advisorToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"REFUSED","reason":"  "}
                                """))
                .andExpect(status().isBadRequest());

        assertThat(repository.findById(request.getId()).orElseThrow().getStatus())
                .isEqualTo(CreditRequestStatus.PENDING);

        mockMvc.perform(post("/advisor/credit-requests/{reference}/decision", request.getReference())
                        .with(advisorToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "decision",
                                "REFUSED",
                                "reason",
                                "x".repeat(2001)
                        ))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(kafkaTemplate);

        mockMvc.perform(post("/advisor/credit-requests/{reference}/decision", request.getReference())
                        .with(advisorToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"REFUSED","reason":"Revenus insuffisants"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUSED"))
                .andExpect(jsonPath("$.decisionReason").value("Revenus insuffisants"))
                .andExpect(jsonPath("$.decidedAt").isNotEmpty());

        ArgumentCaptor<CreditRequestDecisionEvent> eventCaptor =
                ArgumentCaptor.forClass(CreditRequestDecisionEvent.class);
        verify(kafkaTemplate).send(
                eq("credit-request-events"),
                eq(request.getReference()),
                eventCaptor.capture()
        );
        assertThat(eventCaptor.getValue().eventType()).isEqualTo("CREDIT_REQUEST_DECIDED");
        assertThat(eventCaptor.getValue().decision()).isEqualTo("REFUSED");
        assertThat(eventCaptor.getValue().eventId()).isNotNull();
    }

    @Test
    void decisionEventsHaveUniqueIds() throws Exception {
        CreditRequest accepted = saveRequest(
                "CR-event-accepted",
                "client-a",
                CreditRequestStatus.PENDING,
                Instant.parse("2026-03-01T10:00:00Z")
        );
        CreditRequest refused = saveRequest(
                "CR-event-refused",
                "client-b",
                CreditRequestStatus.PENDING,
                Instant.parse("2026-03-02T10:00:00Z")
        );

        mockMvc.perform(post("/advisor/credit-requests/{reference}/decision", accepted.getReference())
                        .with(advisorToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"ACCEPTED"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/advisor/credit-requests/{reference}/decision", refused.getReference())
                        .with(advisorToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"decision":"REFUSED","reason":"Motif"}
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<CreditRequestDecisionEvent> eventCaptor =
                ArgumentCaptor.forClass(CreditRequestDecisionEvent.class);
        verify(kafkaTemplate, times(2)).send(
                eq("credit-request-events"),
                anyString(),
                eventCaptor.capture()
        );
        assertThat(eventCaptor.getAllValues())
                .extracting(CreditRequestDecisionEvent::eventId)
                .doesNotHaveDuplicates();
    }

    @Test
    void advisorStatisticsCountRequestsBySubmissionDateAndAverageDecisionDelay() throws Exception {
        saveRequest(
                "CR-stats-pending",
                "client-a",
                CreditRequestStatus.PENDING,
                Instant.parse("2026-03-02T12:00:00Z")
        );
        saveDecidedRequest(
                "CR-stats-accepted",
                CreditRequestStatus.ACCEPTED,
                Instant.parse("2026-03-02T10:00:00Z"),
                Instant.parse("2026-03-02T11:00:00Z")
        );
        saveDecidedRequest(
                "CR-stats-refused",
                CreditRequestStatus.REFUSED,
                Instant.parse("2026-03-03T10:00:00Z"),
                Instant.parse("2026-03-03T12:00:00Z")
        );
        saveRequest(
                "CR-stats-outside",
                "client-a",
                CreditRequestStatus.PENDING,
                Instant.parse("2026-03-04T10:00:00Z")
        );

        mockMvc.perform(get("/advisor/credit-requests/statistics")
                        .with(advisorToken())
                        .param("from", "2026-03-02")
                        .param("to", "2026-03-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingCount").value(1))
                .andExpect(jsonPath("$.acceptedCount").value(1))
                .andExpect(jsonPath("$.refusedCount").value(1))
                .andExpect(jsonPath("$.averageDecisionTimeSeconds").value(5400.00));
    }

    @Test
    void advisorEndpointsRequireAdvisorRole() throws Exception {
        mockMvc.perform(get("/advisor/credit-requests").with(clientToken("client-a")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/advisor/credit-requests/statistics")
                        .with(advisorToken())
                        .param("from", "2026-03-04")
                        .param("to", "2026-03-02"))
                .andExpect(status().isBadRequest());
    }

    private CreditRequest saveRequest(
            String reference,
            String subject,
            CreditRequestStatus status,
            Instant submittedAt
    ) {
        return repository.save(new CreditRequest(
                reference,
                new BigDecimal("12500.00"),
                24,
                subject,
                status,
                CreditRequestChannel.ANGULAR,
                submittedAt
        ));
    }

    private CreditRequest saveDecidedRequest(
            String reference,
            CreditRequestStatus status,
            Instant submittedAt,
            Instant decidedAt
    ) {
        CreditRequest request = saveRequest(reference, "client-a", CreditRequestStatus.PENDING, submittedAt);
        request.decide(status, status == CreditRequestStatus.REFUSED ? "Motif de test" : null, decidedAt);
        return repository.save(request);
    }

    private RequestPostProcessor advisorToken() {
        return jwt()
                .authorities(new SimpleGrantedAuthority("ROLE_Conseiller"))
                .jwt(token -> token
                        .claim("sub", "advisor-a")
                        .claim("realm_access", java.util.Map.of(
                                "roles", java.util.List.of("Conseiller")
                        )));
    }

    private RequestPostProcessor clientToken(String subject) {
        return jwt()
        .authorities(new SimpleGrantedAuthority("ROLE_Client"))
        .jwt(token -> token
        .claim("sub", subject)
        .claim("realm_access", java.util.Map.of("roles", java.util.List.of("Client"))));
    }

    private RequestPostProcessor botToken() {
        return jwt()
        .authorities(new SimpleGrantedAuthority("ROLE_TELEGRAM_BOT"))
        .jwt(token -> token
        .claim("sub", "telegram-bot")
        .claim("realm_access", java.util.Map.of("roles", java.util.List.of("TELEGRAM_BOT"))));
    }
}
