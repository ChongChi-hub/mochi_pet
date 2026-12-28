package com.petcare.catalog;

import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.repository.ProductRepository;
import com.petcare.common.security.JwtService;
import com.petcare.support.AbstractIntegrationTest;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class ProductReviewIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private Long targetProductId;

    @AfterEach
    void cleanUp() {
        if (targetProductId != null && !createdUserIds.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(createdUserIds.size(), "?"));
            List<Object> params = new ArrayList<>();
            params.add(targetProductId);
            params.addAll(createdUserIds);
            jdbcTemplate.update(
                    "DELETE FROM product_reviews WHERE product_id = ? AND customer_id IN (" + placeholders + ")",
                    params.toArray()
            );
        }
        if (!createdUserIds.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(createdUserIds.size(), "?"));
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", createdUserIds.toArray());
            createdUserIds.clear();
        }
    }

    @Test
    void productReviews_defaultFiveStarsWhenEmptyAndRecalculateOnBadAndUpdatedRatings() throws Exception {
        Product product = productRepository.findAll().stream()
                .filter(p -> p.getDeletedAt() == null && p.getStatus() == ProductStatus.ACTIVE)
                .findFirst()
                .orElseThrow();
        targetProductId = product.getId();
        String slug = product.getSlug();

        TestUser customer1 = createTestUser("rev.c1", UserRole.CUSTOMER);
        TestUser customer2 = createTestUser("rev.c2", UserRole.CUSTOMER);
        TestUser admin = createTestUser("rev.admin", UserRole.ADMIN);

        // Initial state defaults to 5.0 stars when there are 0 reviews
        mockMvc.perform(get("/api/v1/products/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.averageRating").value(5.0))
                .andExpect(jsonPath("$.data.reviewCount").value(0));

        mockMvc.perform(get("/api/v1/products/" + slug + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.averageRating").value(5.0))
                .andExpect(jsonPath("$.data.reviewCount").value(0));

        // RBAC checks
        mockMvc.perform(post("/api/v1/products/" + slug + "/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 1, "comment", "Bad"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/products/" + slug + "/reviews")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 1, "comment", "Admin"))))
                .andExpect(status().isForbidden());

        // Customer 1 leaves a 1-star review -> drops product rating to 1.0
        mockMvc.perform(post("/api/v1/products/" + slug + "/reviews")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 1, "comment", "Bé không hợp"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.averageRating").value(1.0))
                .andExpect(jsonPath("$.data.reviewCount").value(1))
                .andExpect(jsonPath("$.data.reviews[0].mine").value(true));

        // Customer 2 leaves a 5-star review -> (1 + 5) / 2 = 3.0
        mockMvc.perform(post("/api/v1/products/" + slug + "/reviews")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 5, "comment", "Rất tốt"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.averageRating").value(3.0))
                .andExpect(jsonPath("$.data.reviewCount").value(2));

        // Customer 1 updates their rating from 1 to 4 -> (4 + 5) / 2 = 4.5
        mockMvc.perform(post("/api/v1/products/" + slug + "/reviews")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("rating", 4, "comment", "Đổi sang 4 sao"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.averageRating").value(closeTo(4.5, 0.01)))
                .andExpect(jsonPath("$.data.reviewCount").value(2));

        // Detail endpoint reflects updated rating
        mockMvc.perform(get("/api/v1/products/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.averageRating").value(closeTo(4.5, 0.01)))
                .andExpect(jsonPath("$.data.reviewCount").value(2));

        // Fetch review id from admin list & test RBAC + Admin reply
        mockMvc.perform(get("/api/v1/admin/reviews")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer1)))
                .andExpect(status().isForbidden());

        var adminListResult = mockMvc.perform(get("/api/v1/admin/reviews?unrepliedOnly=true")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode dataNode = objectMapper.readTree(adminListResult.getResponse().getContentAsString()).path("data");
        long reviewId = dataNode.get(0).path("id").asLong();

        mockMvc.perform(put("/api/v1/admin/reviews/" + reviewId + "/reply")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reply", "Fake reply"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/admin/reviews/" + reviewId + "/reply")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "reply", "Cảm ơn bạn đã góp ý, Mochi Pet đã ghi nhận và cải thiện ngay ạ."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.adminReply").value("Cảm ơn bạn đã góp ý, Mochi Pet đã ghi nhận và cải thiện ngay ạ."))
                .andExpect(jsonPath("$.data.adminReplyAuthorName").value(admin.user().getFullName()));

        // Public product reviews show Admin reply
        mockMvc.perform(get("/api/v1/products/" + slug + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviews[0].adminReply").value("Cảm ơn bạn đã góp ý, Mochi Pet đã ghi nhận và cải thiện ngay ạ."));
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
