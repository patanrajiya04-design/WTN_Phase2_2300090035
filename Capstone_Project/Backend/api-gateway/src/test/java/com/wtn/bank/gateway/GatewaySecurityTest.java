package com.wtn.bank.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(properties = {"eureka.client.enabled=false"})
@AutoConfigureWebTestClient
class GatewaySecurityTest {

    @Autowired WebTestClient client;

    @Test
    void requestsWithoutAValidTokenStopAtTheGateway() {
        client.get().uri("/api/accounts").exchange().expectStatus().isUnauthorized();
        client.get().uri("/api/accounts").header("Authorization", "Bearer not-a-token")
                .exchange().expectStatus().isUnauthorized();
    }
}
