package com.petcare.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class OsrmRoutingServiceTest {

    @Test
    void returnsDrivingDistanceInKmWhenOsrmRespondsOk() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://router.project-osrm.org/route/v1/driving/106.700000,10.770000;106.750000,10.820000?overview=false"))
                .andRespond(withSuccess("""
                        {
                          "code": "Ok",
                          "routes": [
                            { "distance": 14012.3, "duration": 900.0 }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        OsrmRoutingService service = new OsrmRoutingService(
                builder,
                true,
                "https://router.project-osrm.org",
                2500
        );

        Optional<Double> km = service.getDrivingDistanceKm(10.77, 106.70, 10.82, 106.75);
        assertThat(km).contains(14.01);
        server.verify();
    }

    @Test
    void returnsEmptyWhenOsrmFailsOrDisabled() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://router.project-osrm.org/route/v1/driving/106.700000,10.770000;106.750000,10.820000?overview=false"))
                .andRespond(withServerError());

        OsrmRoutingService enabledService = new OsrmRoutingService(
                builder,
                true,
                "https://router.project-osrm.org",
                2500
        );
        assertThat(enabledService.getDrivingDistanceKm(10.77, 106.70, 10.82, 106.75)).isEmpty();
        server.verify();

        OsrmRoutingService disabledService = new OsrmRoutingService(
                RestClient.builder(),
                false,
                "https://router.project-osrm.org",
                2500
        );
        assertThat(disabledService.getDrivingDistanceKm(10.77, 106.70, 10.82, 106.75)).isEmpty();
    }
}
