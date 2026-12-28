package com.petcare.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.catalog.domain.Category;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductImage;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import com.petcare.catalog.repository.CategoryRepository;
import com.petcare.catalog.repository.ProductImageRepository;
import com.petcare.catalog.repository.ProductRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.security.JwtService;
import com.petcare.order.repository.CartRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.time.Instant;
import java.util.ArrayList;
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
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class CartIntegrationTest extends AbstractIntegrationTest {

    private static final String CART_ENDPOINT = "/api/v1/cart";
    private static final String CART_ITEMS_ENDPOINT = "/api/v1/cart/items";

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
    private ProductImageRepository productImageRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();

    @AfterEach
    void cleanUpTestData() {
        if (!createdUserIds.isEmpty()) {
            String placeholders = placeholders(createdUserIds.size());
            Object[] args = createdUserIds.toArray();
            jdbcTemplate.update(
                    "DELETE FROM cart_items WHERE cart_id IN (SELECT id FROM carts WHERE user_id IN (" + placeholders + "))",
                    args
            );
            jdbcTemplate.update("DELETE FROM carts WHERE user_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", args);
            createdUserIds.clear();
        }
        if (!createdProductIds.isEmpty()) {
            String placeholders = placeholders(createdProductIds.size());
            Object[] args = createdProductIds.toArray();
            jdbcTemplate.update("DELETE FROM product_images WHERE product_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM product_variants WHERE product_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM products WHERE id IN (" + placeholders + ")", args);
            createdProductIds.clear();
        }
    }

    @Test
    void getCart_whenNoCartExists_returnsEmptyCartWithoutPersistingRow() throws Exception {
        TestUser customer = createTestUser("cart.empty", UserRole.CUSTOMER);

        mockMvc.perform(get(CART_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items").isArray())
                .andExpect(jsonPath("$.data.items.length()").value(0))
                .andExpect(jsonPath("$.data.totalQuantity").value(0))
                .andExpect(jsonPath("$.data.subtotal").value(0));

        assertThat(cartRepository.findByUserId(customer.user().getId())).isEmpty();
    }

    @Test
    void cartLifecycle_addAccumulateUpdateDeleteAndClear_computesTotalsAndImageOrder() throws Exception {
        TestUser customer = createTestUser("cart.lifecycle", UserRole.CUSTOMER);

        Product productWithImages = createTestProduct("Mochi Salmon Bites", ProductStatus.ACTIVE, null);
        createProductImage(productWithImages, "https://cdn.mochi.local/second.jpg", 2);
        createProductImage(productWithImages, "https://cdn.mochi.local/first.jpg", 1);
        ProductVariant variantA = createVariant(productWithImages, "Gói 500g", 120_000L, 10);

        Product productWithoutImage = createTestProduct("Mochi Catnip Toy", ProductStatus.ACTIVE, null);
        ProductVariant variantB = createVariant(productWithoutImage, "Màu xanh", 45_000L, 5);

        // Add variantA twice -> accumulates quantity to 3
        mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", variantA.getId(), "quantity", 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalQuantity").value(2))
                .andExpect(jsonPath("$.data.subtotal").value(240_000));

        MvcResult secondAddResult = mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", variantA.getId(), "quantity", 1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].variantId").value(variantA.getId()))
                .andExpect(jsonPath("$.data.items[0].productId").value(productWithImages.getId()))
                .andExpect(jsonPath("$.data.items[0].productName").value("Mochi Salmon Bites"))
                .andExpect(jsonPath("$.data.items[0].productSlug").value(productWithImages.getSlug()))
                .andExpect(jsonPath("$.data.items[0].variantName").value("Gói 500g"))
                .andExpect(jsonPath("$.data.items[0].sku").value(variantA.getSku()))
                .andExpect(jsonPath("$.data.items[0].unitPrice").value(120_000))
                .andExpect(jsonPath("$.data.items[0].quantity").value(3))
                .andExpect(jsonPath("$.data.items[0].stockQty").value(10))
                .andExpect(jsonPath("$.data.items[0].lineTotal").value(360_000))
                .andExpect(jsonPath("$.data.items[0].imageUrl").value("https://cdn.mochi.local/first.jpg"))
                .andExpect(jsonPath("$.data.items[0].available").value(true))
                .andExpect(jsonPath("$.data.totalQuantity").value(3))
                .andExpect(jsonPath("$.data.subtotal").value(360_000))
                .andReturn();

        long itemAId = readData(secondAddResult).path("items").get(0).path("id").asLong();

        // Add variantB -> ordered by id ASC, null imageUrl when product has no images
        MvcResult thirdAddResult = mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", variantB.getId(), "quantity", 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].id").value(itemAId))
                .andExpect(jsonPath("$.data.items[1].variantId").value(variantB.getId()))
                .andExpect(jsonPath("$.data.items[1].imageUrl").isEmpty())
                .andExpect(jsonPath("$.data.items[1].lineTotal").value(90_000))
                .andExpect(jsonPath("$.data.totalQuantity").value(5))
                .andExpect(jsonPath("$.data.subtotal").value(450_000))
                .andReturn();

        long itemBId = readData(thirdAddResult).path("items").get(1).path("id").asLong();

        // Update itemA quantity to 4
        mockMvc.perform(put(CART_ITEMS_ENDPOINT + "/" + itemAId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quantity", 4))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].quantity").value(4))
                .andExpect(jsonPath("$.data.items[0].lineTotal").value(480_000))
                .andExpect(jsonPath("$.data.totalQuantity").value(6))
                .andExpect(jsonPath("$.data.subtotal").value(570_000));

        // Update itemB quantity to 0 -> deletes itemB
        mockMvc.perform(put(CART_ITEMS_ENDPOINT + "/" + itemBId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quantity", 0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value(itemAId))
                .andExpect(jsonPath("$.data.totalQuantity").value(4))
                .andExpect(jsonPath("$.data.subtotal").value(480_000));

        // Add variantB back, then DELETE itemA by itemId, then DELETE /api/v1/cart to clear
        mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", variantB.getId(), "quantity", 1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(2));

        mockMvc.perform(delete(CART_ITEMS_ENDPOINT + "/" + itemAId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].variantId").value(variantB.getId()))
                .andExpect(jsonPath("$.data.totalQuantity").value(1))
                .andExpect(jsonPath("$.data.subtotal").value(45_000));

        mockMvc.perform(delete(CART_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0))
                .andExpect(jsonPath("$.data.totalQuantity").value(0))
                .andExpect(jsonPath("$.data.subtotal").value(0));

        mockMvc.perform(get(CART_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));
    }

    @Test
    void addOrUpdateItem_whenExceedingStock_returns409OutOfStock() throws Exception {
        TestUser customer = createTestUser("cart.stock", UserRole.CUSTOMER);
        Product product = createTestProduct("Mochi Limited Treats", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Hộp 200g", 85_000L, 3);

        // Initial add exceeding stock
        mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", variant.getId(), "quantity", 4))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("OUT_OF_STOCK"));

        // Valid add of 2
        MvcResult addResult = mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", variant.getId(), "quantity", 2))))
                .andExpect(status().isOk())
                .andReturn();
        long itemId = readData(addResult).path("items").get(0).path("id").asLong();

        // Cumulative add exceeding stock (2 + 2 > 3)
        mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", variant.getId(), "quantity", 2))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("OUT_OF_STOCK"));

        // Update exceeding stock (4 > 3)
        mockMvc.perform(put(CART_ITEMS_ENDPOINT + "/" + itemId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quantity", 4))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("OUT_OF_STOCK"));

        // Cart item remains at 2
        mockMvc.perform(get(CART_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].quantity").value(2));
    }

    @Test
    void hiddenOrDeletedProduct_returns404OnAddAndUpdate_andMarksAvailableFalseOnGet() throws Exception {
        TestUser customer = createTestUser("cart.hidden", UserRole.CUSTOMER);
        Product hiddenProduct = createTestProduct("Mochi Hidden Snack", ProductStatus.HIDDEN, null);
        ProductVariant hiddenVariant = createVariant(hiddenProduct, "100g", 50_000L, 10);

        Product deletedProduct = createTestProduct("Mochi Deleted Snack", ProductStatus.ACTIVE, Instant.now());
        ProductVariant deletedVariant = createVariant(deletedProduct, "100g", 60_000L, 10);

        mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", hiddenVariant.getId(), "quantity", 1))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", deletedVariant.getId(), "quantity", 1))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Product active at add time, then hidden later -> update non-zero fails with 404, GET marks available=false
        Product activeThenHidden = createTestProduct("Mochi Transition Snack", ProductStatus.ACTIVE, null);
        ProductVariant transitionVariant = createVariant(activeThenHidden, "250g", 95_000L, 5);

        MvcResult addedResult = mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", transitionVariant.getId(), "quantity", 1))))
                .andExpect(status().isOk())
                .andReturn();
        long itemId = readData(addedResult).path("items").get(0).path("id").asLong();

        activeThenHidden.setStatus(ProductStatus.HIDDEN);
        productRepository.saveAndFlush(activeThenHidden);

        mockMvc.perform(get(CART_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].available").value(false));

        mockMvc.perform(put(CART_ITEMS_ENDPOINT + "/" + itemId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quantity", 2))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Setting quantity to 0 still removes the unavailable item
        mockMvc.perform(put(CART_ITEMS_ENDPOINT + "/" + itemId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quantity", 0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));
    }

    @Test
    void ownershipIsolation_otherCustomerCannotUpdateOrDeleteItem() throws Exception {
        TestUser customerA = createTestUser("cart.ownerA", UserRole.CUSTOMER);
        TestUser customerB = createTestUser("cart.ownerB", UserRole.CUSTOMER);

        Product product = createTestProduct("Mochi Collar", ProductStatus.ACTIVE, null);
        ProductVariant variant = createVariant(product, "Size M", 75_000L, 10);

        MvcResult added = mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", variant.getId(), "quantity", 2))))
                .andExpect(status().isOk())
                .andReturn();
        long itemAId = readData(added).path("items").get(0).path("id").asLong();

        mockMvc.perform(put(CART_ITEMS_ENDPOINT + "/" + itemAId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quantity", 1))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(delete(CART_ITEMS_ENDPOINT + "/" + itemAId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Customer A still has quantity 2
        mockMvc.perform(get(CART_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].quantity").value(2));
    }

    @Test
    void rbacAndValidation_rejectNonCustomersAndAnonymousAndInvalidPayloads() throws Exception {
        mockMvc.perform(get(CART_ENDPOINT))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        for (UserRole nonCustomerRole : List.of(UserRole.ADMIN, UserRole.SALES, UserRole.GROOMER)) {
            TestUser staff = createTestUser("cart." + nonCustomerRole.name().toLowerCase(), nonCustomerRole);

            mockMvc.perform(get(CART_ENDPOINT)
                            .header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                            .header(HttpHeaders.AUTHORIZATION, bearer(staff))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("variantId", 1L, "quantity", 1))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(put(CART_ITEMS_ENDPOINT + "/1")
                            .header(HttpHeaders.AUTHORIZATION, bearer(staff))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("quantity", 1))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(delete(CART_ITEMS_ENDPOINT + "/1")
                            .header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

            mockMvc.perform(delete(CART_ENDPOINT)
                            .header(HttpHeaders.AUTHORIZATION, bearer(staff)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
        }

        TestUser customer = createTestUser("cart.validation", UserRole.CUSTOMER);
        mockMvc.perform(post(CART_ITEMS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("variantId", 1L, "quantity", 0))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(put(CART_ITEMS_ENDPOINT + "/1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quantity", -1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private String bearer(TestUser testUser) {
        return "Bearer " + testUser.accessToken();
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
        String accessToken = jwtService.generateAccessToken(saved);
        return new TestUser(saved, accessToken);
    }

    private Product createTestProduct(String name, ProductStatus status, Instant deletedAt) {
        Category category = categoryRepository.findAllByOrderByIdAsc().stream()
                .findFirst()
                .orElseThrow();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Product product = new Product();
        product.setCategory(category);
        product.setName(name);
        product.setSlug("test-cart-" + suffix);
        product.setDescription("Test product for cart integration tests");
        product.setTargetSpecies(TargetSpecies.DOG);
        product.setTargetAgeGroup(TargetAgeGroup.ALL);
        product.setConsumable(true);
        product.setStatus(status);
        product.setDeletedAt(deletedAt);
        Product saved = productRepository.saveAndFlush(product);
        createdProductIds.add(saved.getId());
        return saved;
    }

    private ProductVariant createVariant(Product product, String name, long price, int stockQty) {
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setName(name);
        variant.setSku("SKU-CART-" + suffix);
        variant.setPrice(price);
        variant.setStockQty(stockQty);
        return productVariantRepository.saveAndFlush(variant);
    }

    private ProductImage createProductImage(Product product, String url, int sortOrder) {
        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setUrl(url);
        image.setSortOrder(sortOrder);
        return productImageRepository.saveAndFlush(image);
    }

    private static String placeholders(int count) {
        return String.join(",", java.util.Collections.nCopies(count, "?"));
    }

    private record TestUser(User user, String accessToken) {
    }
}
