package com.petcare.common.security;

import jakarta.servlet.DispatcherType;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Stateless JWT Spring Security configuration with CORS whitelist and JSON error handlers.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final SecurityErrorHandlers securityErrorHandlers;
    private final List<String> allowedOrigins;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            SecurityErrorHandlers securityErrorHandlers,
            @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173,http://localhost:4173,http://127.0.0.1:4173}") List<String> allowedOrigins
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.securityErrorHandlers = securityErrorHandlers;
        this.allowedOrigins = allowedOrigins.stream()
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(securityErrorHandlers)
                        .accessDeniedHandler(securityErrorHandlers)
                )
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/ws", "/ws/**").permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/register/verify-otp",
                                "/api/v1/auth/register/resend-otp",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh",
                                "/api/v1/auth/forgot-password",
                                "/api/v1/auth/reset-password"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/services/*/quote").hasRole("CUSTOMER")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/actuator/health",
                                "/sitemap.xml",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/api/v1/categories",
                                "/api/v1/categories/**",
                                "/api/v1/brands",
                                "/api/v1/brands/**",
                                "/api/v1/products",
                                "/api/v1/products/**",
                                "/api/v1/services",
                                "/api/v1/services/*",
                                "/api/v1/branches",
                                "/api/v1/vouchers/available",
                                "/api/v1/theme",
                                "/api/v1/ai/status",
                                "/api/v1/payments/payos/return"
                        ).permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/payments/payos/webhook",
                                "/api/v1/ai/chat"
                        ).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/products/*/reviews").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.DELETE,
                                "/api/v1/admin/categories/*",
                                "/api/v1/admin/products/*"
                        ).hasRole("ADMIN")
                        .requestMatchers(
                                "/api/v1/admin/categories/**",
                                "/api/v1/admin/brands/**",
                                "/api/v1/admin/products/**",
                                "/api/v1/admin/variants/**",
                                "/api/v1/admin/inventory/**",
                                "/api/v1/admin/orders/**"
                        ).hasAnyRole("ADMIN", "SALES")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/bookings/*/balance-payment")
                        .hasAnyRole("ADMIN", "SALES")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/admin/bookings/*/assign")
                        .hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/bookings/**").hasAnyRole("ADMIN", "SALES")
                        .requestMatchers("/api/v1/staff/bookings/**").hasAnyRole("GROOMER", "ADMIN")
                        .requestMatchers("/api/v1/shipper/orders/**").hasAnyRole("SHIPPER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/payments/*/refund").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/users/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/support/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/support/**").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/admin/reports/low-stock").hasAnyRole("ADMIN", "SALES")
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("X-Request-Id"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
