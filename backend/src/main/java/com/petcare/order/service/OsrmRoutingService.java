package com.petcare.order.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Resolves real driving route distance in kilometers via OSRM so checkout shipping fees
 * match the live driving route shown to shippers and customers, with graceful fallback.
 */
@Service
public class OsrmRoutingService {

    private static final Logger log = LoggerFactory.getLogger(OsrmRoutingService.class);

    private final RestClient restClient;
    private final boolean enabled;

    @Autowired
    public OsrmRoutingService(
            RestClient.Builder restClientBuilder,
            @Value("${app.routing.osrm-enabled:true}") boolean enabled,
            @Value("${app.routing.osrm-base-url:https://router.project-osrm.org}") String baseUrl,
            @Value("${app.routing.osrm-timeout-ms:2500}") int timeoutMs
    ) {
        this.enabled = enabled;
        String normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.restClient = restClientBuilder
                .baseUrl(normalizedBase)
                .build();
    }

    /**
     * Queries OSRM for the shortest driving route distance between two WGS-84 coordinates.
     *
     * @return distance in km rounded to 2 decimal places, or empty if disabled/unavailable.
     */
    public Optional<Double> getDrivingDistanceKm(double fromLat, double fromLng, double toLat, double toLng) {
        if (!enabled) {
            return Optional.empty();
        }
        if (Math.abs(fromLat - toLat) < 1e-6 && Math.abs(fromLng - toLng) < 1e-6) {
            return Optional.of(0.0);
        }
        String coords = String.format(
                Locale.ROOT,
                "%.6f,%.6f;%.6f,%.6f",
                fromLng, fromLat, toLng, toLat
        );
        try {
            JsonNode body = restClient.get()
                    .uri("/route/v1/driving/" + coords + "?overview=false")
                    .retrieve()
                    .body(JsonNode.class);
            if (body == null || !"Ok".equalsIgnoreCase(body.path("code").asText())) {
                return Optional.empty();
            }
            JsonNode routes = body.path("routes");
            if (!routes.isArray() || routes.isEmpty()) {
                return Optional.empty();
            }
            double meters = routes.get(0).path("distance").asDouble(-1);
            if (meters < 0) {
                return Optional.empty();
            }
            double km = Math.round((meters / 1000.0) * 100.0) / 100.0;
            return Optional.of(km);
        } catch (Exception ex) {
            log.warn("OSRM driving distance lookup failed ({}), falling back to Haversine: {}",
                    coords, ex.getMessage());
            return Optional.empty();
        }
    }
}
