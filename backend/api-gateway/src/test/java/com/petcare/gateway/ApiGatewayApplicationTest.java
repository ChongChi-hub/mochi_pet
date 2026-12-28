package com.petcare.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;

@SpringBootTest(properties = {
        "app.jwt.secret=test-only-secret-key-with-at-least-64-bytes-length-for-hs256-algorithm"
})
class ApiGatewayApplicationTest {

    @Autowired
    private RouteLocator routeLocator;

    @Test
    void loadsAllMicroserviceGatewayRoutes() {
        List<String> routeIds = routeLocator.getRoutes()
                .map(Route::getId)
                .collectList()
                .block();

        assertThat(routeIds).containsExactlyInAnyOrder(
                "identity-service",
                "commerce-service",
                "booking-service",
                "payment-service",
                "engagement-service-api",
                "engagement-service-ws"
        );
    }
}
