package org.yassine.gatewayservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class GatewayServiceApplicationTests {

    @Value("${spring.cloud.gateway.server.webmvc.routes[2].predicates[0]}")
    private String commercialServicePathPredicate;

    @Test
    void contextLoads() {
    }

    @Test
    void commercialGatewayRouteIncludesInvoiceEndpoints() {
        assertTrue(commercialServicePathPredicate.contains("/api/invoices/**"));
    }

}
