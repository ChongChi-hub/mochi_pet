package com.petcare.theme;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.security.JwtService;
import com.petcare.notification.websocket.StompJwtChannelInterceptor;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.theme.domain.SiteTheme;
import com.petcare.theme.repository.SiteSettingRepository;
import com.petcare.theme.service.SiteThemeService;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class ThemeIntegrationTest extends AbstractIntegrationTest {

    private static final String PUBLIC_THEME = "/api/v1/theme";
    private static final String ADMIN_THEME = "/api/v1/admin/theme";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SiteSettingRepository siteSettingRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StompJwtChannelInterceptor stompJwtChannelInterceptor;

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update(
                "INSERT INTO site_settings (setting_key, setting_value, updated_at, updated_by) "
                        + "VALUES (?, ?, NOW(), NULL) "
                        + "ON CONFLICT (setting_key) DO UPDATE SET setting_value = EXCLUDED.setting_value, "
                        + "updated_at = NOW(), updated_by = NULL",
                SiteThemeService.ACTIVE_THEME_KEY,
                SiteTheme.CHRISTMAS.getId()
        );
        if (!createdUserIds.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(createdUserIds.size(), "?"));
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", createdUserIds.toArray());
            createdUserIds.clear();
        }
    }

    @Test
    void themeEndpoints_supportPublicGetAdminSwitchValidationAndRbac() throws Exception {
        TestUser admin = createTestUser("theme.admin", UserRole.ADMIN);
        TestUser customer = createTestUser("theme.cust", UserRole.CUSTOMER);
        TestUser sales = createTestUser("theme.sales", UserRole.SALES);

        // Public GET works without authentication
        mockMvc.perform(get(PUBLIC_THEME))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.activeTheme").value("christmas"));

        // RBAC checks on PUT /api/v1/admin/theme
        mockMvc.perform(put(ADMIN_THEME)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("activeTheme", "new_year"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put(ADMIN_THEME)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("activeTheme", "new_year"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put(ADMIN_THEME)
                        .header(HttpHeaders.AUTHORIZATION, bearer(sales))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("activeTheme", "new_year"))))
                .andExpect(status().isForbidden());

        // Validation checks
        mockMvc.perform(put(ADMIN_THEME)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("activeTheme", "halloween"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // Admin switches to new_year
        mockMvc.perform(put(ADMIN_THEME)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("activeTheme", " NEW_YEAR "))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeTheme").value("new_year"))
                .andExpect(jsonPath("$.data.updatedAt").isNotEmpty());

        mockMvc.perform(get(PUBLIC_THEME))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeTheme").value("new_year"));

        var saved = siteSettingRepository.findById(SiteThemeService.ACTIVE_THEME_KEY).orElseThrow();
        assertThat(saved.getSettingValue()).isEqualTo("new_year");
        assertThat(saved.getUpdatedBy()).isEqualTo(admin.user().getId());

        // Admin switches to default
        mockMvc.perform(put(ADMIN_THEME)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("activeTheme", "default"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeTheme").value("default"));

        mockMvc.perform(get(PUBLIC_THEME))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeTheme").value("default"));

        // Admin switches across all expanded holiday themes
        for (String themeId : List.of(
                "tet_nguyen_dan",
                "hung_kings",
                "national_day",
                "mid_autumn",
                "vietnam_culture"
        )) {
            mockMvc.perform(put(ADMIN_THEME)
                            .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("activeTheme", themeId))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.activeTheme").value(themeId));

            mockMvc.perform(get(PUBLIC_THEME))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.activeTheme").value(themeId));
        }
    }

    @Test
    void stompSubscribeTopicTheme_permitsAnyAuthenticatedUser() {
        TestUser customer = createTestUser("theme.stomp", UserRole.CUSTOMER);
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination("/topic/theme");
        accessor.setSubscriptionId("sub-theme-1");
        accessor.setUser(new UsernamePasswordAuthenticationToken(
                String.valueOf(customer.user().getId()),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))
        ));

        var message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
        MessageChannel dummyChannel = (msg, timeout) -> true;
        var result = stompJwtChannelInterceptor.preSend(message, dummyChannel);
        assertThat(result).isNotNull();
    }

    private TestUser createTestUser(String prefix, UserRole role) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = new User();
        user.setEmail(prefix + "." + suffix + "@petcare.local");
        user.setPasswordHash(passwordEncoder.encode("Password@123"));
        user.setFullName("Test " + prefix);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        return new TestUser(saved, jwtService.generateAccessToken(saved));
    }

    private static String bearer(TestUser user) {
        return "Bearer " + user.token();
    }

    private record TestUser(User user, String token) {
    }
}
