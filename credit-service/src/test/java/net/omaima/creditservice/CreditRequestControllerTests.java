package net.omaima.creditservice;

import net.omaima.creditservice.entities.CreditRequest;
import net.omaima.creditservice.enums.CreditRequestStatus;
import net.omaima.creditservice.enums.CreditRequestChannel;
import net.omaima.creditservice.events.CreditRequestCreatedEvent;
import net.omaima.creditservice.repository.CreditRequestRepository;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class CreditRequestControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CreditRequestRepository repository;

    @MockitoBean
    private KafkaTemplate<String, CreditRequestCreatedEvent> kafkaTemplate;

    @BeforeEach
    void clearRequests() {
        repository.deleteAll();
        when(kafkaTemplate.send(
                anyString(),
                anyString(),
                any(CreditRequestCreatedEvent.class)
        )).thenReturn(CompletableFuture.completedFuture(null));
    }

    @Test
    void createStoresRequestWithGeneratedReferenceAndPendingStatus() throws Exception {
        mockMvc.perform(post("/credit-requests")
                        .principal(() -> "client-a")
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
    void rejectsNonPositiveAmountAndDuration() throws Exception {
        mockMvc.perform(post("/credit-requests")
                        .principal(() -> "client-a")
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
                        .principal(() -> "client-a")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/credit-requests")
                        .principal(() -> "client-a")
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

        mockMvc.perform(get("/credit-requests/mine").principal(() -> "client-a"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reference").value(request.getReference()));

        mockMvc.perform(get("/credit-requests/" + request.getReference())
                        .principal(() -> "client-b"))
                .andExpect(status().isNotFound());
    }
}
