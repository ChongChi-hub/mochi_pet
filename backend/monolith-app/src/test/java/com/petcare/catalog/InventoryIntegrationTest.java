package com.petcare.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.catalog.domain.Category;
import com.petcare.catalog.domain.InventoryMovement;
import com.petcare.catalog.domain.InventoryMovementReason;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import com.petcare.catalog.repository.CategoryRepository;
import com.petcare.catalog.repository.InventoryMovementRepository;
import com.petcare.catalog.repository.ProductRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.security.JwtService;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class InventoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private InventoryMovementRepository inventoryMovementRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdProductIds = new ArrayList<>();
    private final List<Long> createdCategoryIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanUpTestData() {
        if (!createdProductIds.isEmpty()) {
            String placeholders = String.join(",", createdProductIds.stream().map(id -> "?").toList());
            Object[] args = createdProductIds.toArray();
            jdbcTemplate.update(
                    "DELETE FROM inventory_movements WHERE variant_id IN (SELECT id FROM product_variants WHERE product_id IN ("
                            + placeholders + "))",
                    args
            );
            jdbcTemplate.update("DELETE FROM product_variants WHERE product_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM products WHERE id IN (" + placeholders + ")", args);
            createdProductIds.clear();
        }
        if (!createdCategoryIds.isEmpty()) {
            List<Long> reversed = new ArrayList<>(createdCategoryIds);
            Collections.reverse(reversed);
            for (Long categoryId : reversed) {
                jdbcTemplate.update("DELETE FROM categories WHERE id = ?", categoryId);
            }
            createdCategoryIds.clear();
        }
        if (!createdUserIds.isEmpty()) {
            String placeholders = String.join(",", createdUserIds.stream().map(id -> "?").toList());
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", createdUserIds.toArray());
            createdUserIds.clear();
        }
    }

    @Test
    void salesAndAdminCanListImportAdjustAndQueryMovements() throws Exception {
        User salesUser = createTestUser("sales.inventory", UserRole.SALES);
        User adminUser = createTestUser("admin.inventory", UserRole.ADMIN);
        String salesToken = jwtService.generateAccessToken(salesUser);
        String adminToken = jwtService.generateAccessToken(adminUser);

        String suffix = String.valueOf(System.nanoTime());
        Category category = createCategory("Inv Cat " + suffix, "inv-cat-" + suffix);

        Product activeProduct = createProduct(category, "Salmon Bites " + suffix, "salmon-bites-" + suffix, ProductStatus.ACTIVE, null);
        Product hiddenProduct = createProduct(category, "Hidden Toy " + suffix, "hidden-toy-" + suffix, ProductStatus.HIDDEN, null);
        Product deletedProduct = createProduct(category, "Deleted Snack " + suffix, "deleted-snack-" + suffix, ProductStatus.ACTIVE, Instant.now());

        ProductVariant lowStockVariant = createVariant(activeProduct, "INV-LOW-" + suffix, "Small Pack " + suffix, 45_000L, 3);
        ProductVariant normalStockVariant = createVariant(hiddenProduct, "INV-NORM-" + suffix, "Blue Rope " + suffix, 95_000L, 12);
        ProductVariant deletedVariant = createVariant(deletedProduct, "INV-DEL-" + suffix, "Ghost Pack " + suffix, 30_000L, 1);

        // List with q matching product name -> includes active/hidden, excludes deleted
        mockMvc.perform(get("/api/v1/admin/inventory")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .param("q", suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.meta.total").value(2))
                .andExpect(jsonPath("$.data[0].variantId").value(lowStockVariant.getId()))
                .andExpect(jsonPath("$.data[0].sku").value("INV-LOW-" + suffix))
                .andExpect(jsonPath("$.data[0].variantName").value("Small Pack " + suffix))
                .andExpect(jsonPath("$.data[0].productId").value(activeProduct.getId()))
                .andExpect(jsonPath("$.data[0].productName").value("Salmon Bites " + suffix))
                .andExpect(jsonPath("$.data[0].productStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.data[0].price").value(45_000))
                .andExpect(jsonPath("$.data[0].stockQty").value(3))
                .andExpect(jsonPath("$.data[1].variantId").value(normalStockVariant.getId()))
                .andExpect(jsonPath("$.data[1].productStatus").value("HIDDEN"));

        // List with lowStockThreshold=5 and q matching variant name (case-insensitive)
        mockMvc.perform(get("/api/v1/admin/inventory")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .param("lowStockThreshold", "5")
                        .param("q", "small pack " + suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].variantId").value(lowStockVariant.getId()));

        // List with q matching SKU
        mockMvc.perform(get("/api/v1/admin/inventory")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .param("q", "INV-NORM-" + suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].variantId").value(normalStockVariant.getId()));

        // Negative lowStockThreshold -> 400
        mockMvc.perform(get("/api/v1/admin/inventory")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .param("lowStockThreshold", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // SALES imports +10 stock
        mockMvc.perform(post("/api/v1/admin/inventory/import")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", lowStockVariant.getId(),
                                "quantity", 10,
                                "note", "Supplier batch #1"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.variantId").value(lowStockVariant.getId()))
                .andExpect(jsonPath("$.data.stockQty").value(13));

        // ADMIN adjusts -4 with default reason (ADJUST)
        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", lowStockVariant.getId(),
                                "delta", -4,
                                "note", "Damaged bags removed"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stockQty").value(9));

        // Query movements newest-first with pagination
        MvcResult movementsResult = mockMvc.perform(get("/api/v1/admin/inventory/{variantId}/movements", lowStockVariant.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.meta.page").value(0))
                .andExpect(jsonPath("$.meta.size").value(10))
                .andExpect(jsonPath("$.meta.total").value(2))
                .andExpect(jsonPath("$.data[0].variantId").value(lowStockVariant.getId()))
                .andExpect(jsonPath("$.data[0].delta").value(-4))
                .andExpect(jsonPath("$.data[0].reason").value("ADJUST"))
                .andExpect(jsonPath("$.data[0].note").value("Damaged bags removed"))
                .andExpect(jsonPath("$.data[0].createdBy").value(adminUser.getId()))
                .andExpect(jsonPath("$.data[1].delta").value(10))
                .andExpect(jsonPath("$.data[1].reason").value("IMPORT"))
                .andExpect(jsonPath("$.data[1].note").value("Supplier batch #1"))
                .andExpect(jsonPath("$.data[1].createdBy").value(salesUser.getId()))
                .andReturn();

        JsonNode firstMovement = objectMapper.readTree(movementsResult.getResponse().getContentAsString()).path("data").get(0);
        assertThat(firstMovement.path("createdAt").asText()).isNotBlank();

        // Deleted product variant returns 404 on movements, import, and adjust
        mockMvc.perform(get("/api/v1/admin/inventory/{variantId}/movements", deletedVariant.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(post("/api/v1/admin/inventory/import")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", deletedVariant.getId(),
                                "quantity", 2,
                                "note", "Deleted variant import"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", 999_999_999L,
                                "delta", 1,
                                "note", "Missing variant adjust"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Explicit reason=IMPORT is allowed on /adjust
        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", lowStockVariant.getId(),
                                "delta", 2,
                                "reason", "IMPORT",
                                "note", "Manual import correction"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stockQty").value(11));
    }

    @Test
    void customerAndUnauthenticatedCannotAccessInventoryEndpoints() throws Exception {
        User customer = createTestUser("customer.inventory", UserRole.CUSTOMER);
        String customerToken = jwtService.generateAccessToken(customer);

        mockMvc.perform(get("/api/v1/admin/inventory"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/admin/inventory")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/inventory/import")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", 1L,
                                "quantity", 5
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", 1L,
                                "delta", -1,
                                "note", "Unauthorized attempt"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/inventory/{variantId}/movements", 1L)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void validationAndConflictErrorsDoNotMutateDatabase() throws Exception {
        User admin = createTestUser("admin.validation", UserRole.ADMIN);
        String adminToken = jwtService.generateAccessToken(admin);
        String suffix = String.valueOf(System.nanoTime());

        Category category = createCategory("Val Cat " + suffix, "val-cat-" + suffix);
        Product product = createProduct(category, "Val Prod " + suffix, "val-prod-" + suffix, ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "VAL-SKU-" + suffix, "500g", 55_000L, 3);

        // Import quantity <= 0 -> 400
        mockMvc.perform(post("/api/v1/admin/inventory/import")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", variant.getId(),
                                "quantity", 0
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Adjust delta == 0 -> 400
        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", variant.getId(),
                                "delta", 0,
                                "note", "Zero delta"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Adjust blank note -> 400
        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", variant.getId(),
                                "delta", -1,
                                "note", "   "
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Adjust disallowed reason (ORDER / CANCEL) -> 400
        for (String disallowedReason : List.of("ORDER", "CANCEL")) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("variantId", variant.getId());
            body.put("delta", -1);
            body.put("reason", disallowedReason);
            body.put("note", "Disallowed reason test");
            mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(body)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }

        // Negative adjust exceeding stockQty -> 409 CONFLICT without mutating DB
        mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "variantId", variant.getId(),
                                "delta", -4,
                                "note", "Exceeds available stock"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        ProductVariant reloaded = productVariantRepository.findById(variant.getId()).orElseThrow();
        assertThat(reloaded.getStockQty()).isEqualTo(3);
        assertThat(inventoryMovementRepository.findByVariantIdOrderByCreatedAtDescIdDesc(variant.getId())).isEmpty();
    }

    @Test
    void concurrentAdjustWithPessimisticLockNeverDropsStockBelowZero() throws Exception {
        User salesUser = createTestUser("sales.concurrent", UserRole.SALES);
        String salesToken = jwtService.generateAccessToken(salesUser);
        String suffix = String.valueOf(System.nanoTime());

        Category category = createCategory("Conc Cat " + suffix, "conc-cat-" + suffix);
        Product product = createProduct(category, "Conc Prod " + suffix, "conc-prod-" + suffix, ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "CONC-SKU-" + suffix, "1kg", 120_000L, 5);

        int threads = 8;
        CountDownLatch readyLatch = new CountDownLatch(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threads);

        String payload = objectMapper.writeValueAsString(Map.of(
                "variantId", variant.getId(),
                "delta", -2,
                "reason", InventoryMovementReason.ADJUST.name(),
                "note", "Concurrent stock deduction"
        ));

        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<Integer> task = () -> {
                    readyLatch.countDown();
                    assertThat(startLatch.await(10, TimeUnit.SECONDS)).isTrue();
                    MvcResult result = mockMvc.perform(post("/api/v1/admin/inventory/adjust")
                                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(payload))
                            .andReturn();
                    return result.getResponse().getStatus();
                };
                futures.add(executor.submit(task));
            }

            assertThat(readyLatch.await(10, TimeUnit.SECONDS)).isTrue();
            startLatch.countDown();

            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get(15, TimeUnit.SECONDS));
            }

            long okCount = statuses.stream().filter(code -> code == 200).count();
            long conflictCount = statuses.stream().filter(code -> code == 409).count();

            assertThat(okCount).isEqualTo(2);
            assertThat(conflictCount).isEqualTo(6);
        } finally {
            executor.shutdownNow();
        }

        ProductVariant reloaded = productVariantRepository.findById(variant.getId()).orElseThrow();
        assertThat(reloaded.getStockQty()).isEqualTo(1);

        List<InventoryMovement> movements = inventoryMovementRepository.findByVariantIdOrderByCreatedAtDescIdDesc(variant.getId());
        assertThat(movements).hasSize(2);
        assertThat(movements).allSatisfy(movement -> {
            assertThat(movement.getDelta()).isEqualTo(-2);
            assertThat(movement.getReason()).isEqualTo(InventoryMovementReason.ADJUST);
            assertThat(movement.getCreatedByUserId()).isNotNull();
            assertThat(movement.getCreatedByUserId()).isEqualTo(salesUser.getId());
        });
    }

    private User createTestUser(String prefix, UserRole role) {
        User user = new User();
        user.setEmail(prefix + "." + System.nanoTime() + "@petcare.local");
        user.setPasswordHash(passwordEncoder.encode("Password@123"));
        user.setFullName("Test " + role.name());
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.save(user);
        createdUserIds.add(saved.getId());
        return saved;
    }

    private Category createCategory(String name, String slug) {
        Category category = new Category();
        category.setName(name);
        category.setSlug(slug);
        Category saved = categoryRepository.save(category);
        createdCategoryIds.add(saved.getId());
        return saved;
    }

    private Product createProduct(
            Category category,
            String name,
            String slug,
            ProductStatus status,
            Instant deletedAt
    ) {
        Product product = new Product();
        product.setCategory(category);
        product.setName(name);
        product.setSlug(slug);
        product.setTargetSpecies(TargetSpecies.ALL);
        product.setTargetAgeGroup(TargetAgeGroup.ALL);
        product.setConsumable(true);
        product.setStatus(status);
        product.setDeletedAt(deletedAt);
        Product saved = productRepository.save(product);
        createdProductIds.add(saved.getId());
        return saved;
    }

    private ProductVariant createVariant(
            Product product,
            String sku,
            String name,
            long price,
            int stockQty
    ) {
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSku(sku);
        variant.setName(name);
        variant.setPrice(price);
        variant.setStockQty(stockQty);
        return productVariantRepository.save(variant);
    }
}
