package net.omaima.creditservice;

import net.omaima.creditservice.entities.CreditRequest;
import net.omaima.creditservice.enums.CreditRequestStatus;
import net.omaima.creditservice.enums.CreditRequestChannel;
import net.omaima.creditservice.repository.CreditRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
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

    @BeforeEach
    void clearRequests() {
        repository.deleteAll();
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
