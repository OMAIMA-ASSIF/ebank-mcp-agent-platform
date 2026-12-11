package net.omaima.notificationservice;

import net.omaima.notificationservice.entities.CreditRequestNotification;
import net.omaima.notificationservice.entities.CreditRequestNotification.CreditDecision;
import net.omaima.notificationservice.repositories.CreditRequestNotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.datasource.url=jdbc:h2:mem:notification-api-tests;DB_CLOSE_DELAY=-1",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8080/realms/ebank/protocol/openid-connect/certs"
})
@AutoConfigureMockMvc
class NotificationControllerSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CreditRequestNotificationRepository repository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void clearNotifications() {
        repository.deleteAll();
    }

    @Test
    void clientCanOnlyReadNotificationsForTheirSubject() throws Exception {
        Instant occurredAt = Instant.parse("2026-12-10T12:00:00Z");
        repository.save(notification("client-a", "CR-owned", occurredAt));
        repository.save(notification("client-b", "CR-private", occurredAt));

        mockMvc.perform(get("/notifications").with(clientToken("client-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reference").value("CR-owned"))
                .andExpect(jsonPath("$[0].decision").value("ACCEPTED"))
                .andExpect(jsonPath("$[0].clientSubject").doesNotExist());

        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void requiresClientRoleAndAuthentication() throws Exception {
        mockMvc.perform(get("/notifications"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/notifications").with(jwt()
                        .authorities(new SimpleGrantedAuthority("ROLE_Conseiller"))
                        .jwt(token -> token
                                .claim("sub", "advisor-a")
                                .claim("realm_access", java.util.Map.of(
                                        "roles",
                                        java.util.List.of("Conseiller")
                                )))))
                .andExpect(status().isForbidden());
    }

    private CreditRequestNotification notification(String clientSubject, String reference, Instant occurredAt) {
        return CreditRequestNotification.from(new net.omaima.notificationservice.events.CreditRequestDecisionEvent(
                UUID.randomUUID(),
                "CREDIT_REQUEST_DECIDED",
                reference,
                clientSubject,
                CreditDecision.ACCEPTED.name(),
                occurredAt
        ));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor clientToken(String subject) {
        return jwt()
                .authorities(new SimpleGrantedAuthority("ROLE_Client"))
                .jwt(token -> token
                        .claim("sub", subject)
                        .claim("realm_access", java.util.Map.of(
                                "roles",
                                java.util.List.of("Client")
                        )));
    }
}
