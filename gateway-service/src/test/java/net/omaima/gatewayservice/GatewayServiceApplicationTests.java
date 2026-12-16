package net.omaima.gatewayservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest
@AutoConfigureWebTestClient
class GatewayServiceApplicationTests {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void contextLoads() {
    }

    @Test
    void rejectsGatewayApiRequestsWithoutBearerToken() {
        webTestClient.get()
                .uri("/CREDIT-SERVICE/credit-requests/mine")
                .exchange()
                .expectStatus().isUnauthorized();
    }

}
