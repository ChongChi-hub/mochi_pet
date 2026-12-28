package com.petcare.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.catalog.domain.Brand;
import com.petcare.catalog.domain.Category;
import com.petcare.catalog.domain.InventoryMovement;
import com.petcare.catalog.domain.InventoryMovementReason;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductImage;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import com.petcare.catalog.repository.BrandRepository;
import com.petcare.catalog.repository.CategoryRepository;
import com.petcare.catalog.repository.InventoryMovementRepository;
import com.petcare.catalog.repository.ProductImageRepository;
import com.petcare.catalog.repository.ProductRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.security.JwtService;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
class AdminCatalogIntegrationTest extends AbstractIntegrationTest {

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
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private ProductImageRepository productImageRepository;

    @Autowired
    private InventoryMovementRepository inventoryMovementRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdProductIds = new ArrayList<>();
    private final List<Long> createdCategoryIds = new ArrayList<>();
    private final List<Long> createdBrandIds = new ArrayList<>();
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
            jdbcTemplate.update("DELETE FROM product_images WHERE product_id IN (" + placeholders + ")", args);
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
        if (!createdBrandIds.isEmpty()) {
            String placeholders = String.join(",", createdBrandIds.stream().map(id -> "?").toList());
            jdbcTemplate.update("DELETE FROM brands WHERE id IN (" + placeholders + ")", createdBrandIds.toArray());
            createdBrandIds.clear();
        }
        if (!createdUserIds.isEmpty()) {
            String placeholders = String.join(",", createdUserIds.stream().map(id -> "?").toList());
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", createdUserIds.toArray());
            createdUserIds.clear();
        }
    }

    @Test
    void salesCanManageCategoriesBrandsProductsVariantsImagesAndStatusToggle() throws Exception {
        String salesToken = issueUserToken("sales.catalog@petcare.local", UserRole.SALES);
        String suffix = String.valueOf(System.nanoTime());

        // Create parent and child category
        MvcResult parentCatResult = mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Parent Cat " + suffix,
                                "slug", "parent-cat-" + suffix
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.slug").value("parent-cat-" + suffix))
                .andExpect(jsonPath("$.data.parentId").isEmpty())
                .andReturn();
        long parentCatId = readId(parentCatResult);
        createdCategoryIds.add(parentCatId);

        MvcResult childCatResult = mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", parentCatId,
                                "name", "Child Cat " + suffix,
                                "slug", "child-cat-" + suffix
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.parentId").value(parentCatId))
                .andReturn();
        long childCatId = readId(childCatResult);
        createdCategoryIds.add(childCatId);

        mockMvc.perform(put("/api/v1/admin/categories/{id}", childCatId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", parentCatId,
                                "name", "Updated Child Cat " + suffix,
                                "slug", "updated-child-cat-" + suffix
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Updated Child Cat " + suffix))
                .andExpect(jsonPath("$.data.slug").value("updated-child-cat-" + suffix));

        // Create and update brand
        MvcResult brandResult = mockMvc.perform(post("/api/v1/admin/brands")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Brand " + suffix,
                                "logoUrl", "https://cdn.example.com/brand-" + suffix + ".png"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Brand " + suffix))
                .andReturn();
        long brandId = readId(brandResult);
        createdBrandIds.add(brandId);

        mockMvc.perform(put("/api/v1/admin/brands/{id}", brandId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Brand Updated " + suffix,
                                "logoUrl", "https://cdn.example.com/brand-v2-" + suffix + ".png"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Brand Updated " + suffix));

        // Create and update product
        Map<String, Object> createProductPayload = new LinkedHashMap<>();
        createProductPayload.put("categoryId", childCatId);
        createProductPayload.put("brandId", brandId);
        createProductPayload.put("name", "Sales Managed Product " + suffix);
        createProductPayload.put("slug", "sales-managed-product-" + suffix);
        createProductPayload.put("description", "Balanced nutrition for sensitive dogs");
        createProductPayload.put("targetSpecies", "DOG");
        createProductPayload.put("targetAgeGroup", "ADULT");
        createProductPayload.put("isConsumable", true);
        createProductPayload.put("allergenTags", List.of("chicken", "FISH"));
        createProductPayload.put("ingredients", "Salmon, sweet potato");
        createProductPayload.put("status", "ACTIVE");

        MvcResult productResult = mockMvc.perform(post("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createProductPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.slug").value("sales-managed-product-" + suffix))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.allergenTags[0]").value("CHICKEN"))
                .andExpect(jsonPath("$.data.allergenTags[1]").value("FISH"))
                .andReturn();
        long productId = readId(productResult);
        createdProductIds.add(productId);

        Map<String, Object> updateProductPayload = new LinkedHashMap<>(createProductPayload);
        updateProductPayload.put("name", "Updated Sales Product " + suffix);
        updateProductPayload.put("slug", "updated-sales-product-" + suffix);
        updateProductPayload.put("allergenTags", List.of("BEEF"));

        mockMvc.perform(put("/api/v1/admin/products/{id}", productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateProductPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Updated Sales Product " + suffix))
                .andExpect(jsonPath("$.data.slug").value("updated-sales-product-" + suffix))
                .andExpect(jsonPath("$.data.allergenTags.length()").value(1))
                .andExpect(jsonPath("$.data.allergenTags[0]").value("BEEF"));

        // Toggle HIDDEN -> excluded from public API, visible in admin API
        mockMvc.perform(put("/api/v1/admin/products/{id}/status", productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "HIDDEN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("HIDDEN"));

        mockMvc.perform(get("/api/v1/products/{slug}", "updated-sales-product-" + suffix))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .param("status", "HIDDEN")
                        .param("q", suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(productId))
                .andExpect(jsonPath("$.data[0].status").value("HIDDEN"));

        // Out-of-range page preserves meta.total > 0 with empty data
        mockMvc.perform(get("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .param("status", "HIDDEN")
                        .param("q", suffix)
                        .param("page", "99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.page").value(99))
                .andExpect(jsonPath("$.meta.total").value(1))
                .andExpect(jsonPath("$.data.length()").value(0));

        // Toggle back to ACTIVE
        mockMvc.perform(put("/api/v1/admin/products/{id}/status", productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACTIVE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        mockMvc.perform(get("/api/v1/products/{slug}", "updated-sales-product-" + suffix))
                .andExpect(status().isOk());

        // Create variant with initial stockQty=5 -> records IMPORT movement
        MvcResult variantResult = mockMvc.perform(post("/api/v1/admin/products/{id}/variants", productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sku", "SKU-" + suffix,
                                "name", "1.5kg Bag",
                                "price", 250_000L,
                                "stockQty", 5
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sku").value("SKU-" + suffix))
                .andExpect(jsonPath("$.data.stockQty").value(5))
                .andReturn();
        long variantId = readId(variantResult);

        List<InventoryMovement> movements = inventoryMovementRepository.findByVariantIdOrderByCreatedAtDescIdDesc(variantId);
        assertThat(movements).hasSize(1);
        assertThat(movements.getFirst().getReason()).isEqualTo(InventoryMovementReason.IMPORT);
        assertThat(movements.getFirst().getDelta()).isEqualTo(5);

        // Update variant sku, name, price (stockQty must NOT be overwritten directly)
        mockMvc.perform(put("/api/v1/admin/variants/{id}", variantId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sku", "SKU-UPD-" + suffix,
                                "name", "2kg Bag",
                                "price", 310_000L,
                                "stockQty", 999
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sku").value("SKU-UPD-" + suffix))
                .andExpect(jsonPath("$.data.name").value("2kg Bag"))
                .andExpect(jsonPath("$.data.price").value(310_000L))
                .andExpect(jsonPath("$.data.stockQty").value(5));

        // Add and delete product image (SALES is allowed to delete product images)
        MvcResult imageResult = mockMvc.perform(post("/api/v1/admin/products/{id}/images", productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "url", "https://res.cloudinary.com/demo/image/upload/v1/mochi-pet/products/sample.jpg",
                                "sortOrder", 0
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sortOrder").value(0))
                .andReturn();
        long imageId = readId(imageResult);

        // Deleting image with mismatched productId returns 404
        Product otherProduct = createFixtureProduct(
                categoryRepository.findById(childCatId).orElseThrow(),
                brandRepository.findById(brandId).orElseThrow(),
                "other-product-" + suffix
        );
        mockMvc.perform(delete("/api/v1/admin/products/{id}/images/{imageId}", otherProduct.getId(), imageId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(delete("/api/v1/admin/products/{id}/images/{imageId}", productId, imageId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        assertThat(productImageRepository.findById(imageId)).isEmpty();
    }

    @Test
    void rbacSplit_salesBlockedFromDeletesAndAdminUsers_customerBlockedFromAllAdminCatalogRoutes() throws Exception {
        String salesToken = issueUserToken("sales.rbac@petcare.local", UserRole.SALES);
        String customerToken = issueUserToken("customer.rbac@petcare.local", UserRole.CUSTOMER);

        Category existingCat = categoryRepository.findBySlug("thuc-an-cho-cho").orElseThrow();
        Brand existingBrand = brandRepository.findByNameIgnoreCase("Royal Canin").orElseThrow();
        String suffix = String.valueOf(System.nanoTime());
        Product fixture = createFixtureProduct(existingCat, existingBrand, "rbac-fixture-" + suffix);
        ProductVariant variant = productVariantRepository.findByProductIdOrderByIdAsc(fixture.getId()).getFirst();
        ProductImage image = productImageRepository.findByProductIdOrderBySortOrderAscIdAsc(fixture.getId()).getFirst();

        // Unauthenticated
        mockMvc.perform(get("/api/v1/admin/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        // SALES gets 403 on DELETE category, DELETE product, and /admin/users
        mockMvc.perform(delete("/api/v1/admin/categories/{id}", existingCat.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(delete("/api/v1/admin/products/{id}", fixture.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // CUSTOMER gets 403 on all /admin/categories*, /admin/brands*, /admin/products*, /admin/variants*
        mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "X", "slug", "x-" + suffix))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/admin/categories/{id}", existingCat.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "X", "slug", "x-" + suffix))))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/admin/categories/{id}", existingCat.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/brands")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Brand-" + suffix))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/admin/brands/{id}", existingBrand.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Brand-" + suffix))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", existingCat.getId(),
                                "name", "P",
                                "slug", "p-" + suffix,
                                "targetSpecies", "DOG",
                                "targetAgeGroup", "ADULT"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/admin/products/{id}", fixture.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", existingCat.getId(),
                                "name", "P",
                                "slug", fixture.getSlug(),
                                "targetSpecies", "DOG",
                                "targetAgeGroup", "ADULT"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/admin/products/{id}", fixture.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/admin/products/{id}/status", fixture.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "HIDDEN"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/products/{id}/variants", fixture.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sku", "CUST-" + suffix,
                                "name", "Pack",
                                "price", 10_000L
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/admin/variants/{id}", variant.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sku", variant.getSku(),
                                "name", "Pack",
                                "price", 10_000L
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/products/{id}/images", fixture.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "url", "https://cdn.example.com/test.jpg",
                                "sortOrder", 0
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/admin/products/{id}/images/{imageId}", fixture.getId(), image.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void conflicts_duplicateSlugNameSkuAndCategoryWithChildrenOrProducts_return409Conflict() throws Exception {
        String adminToken = issueUserToken("admin.conflict@petcare.local", UserRole.ADMIN);
        String suffix = String.valueOf(System.nanoTime());

        // Duplicate category slug on POST and PUT
        MvcResult cat1Res = mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Cat One " + suffix,
                                "slug", "cat-one-" + suffix
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long cat1Id = readId(cat1Res);
        createdCategoryIds.add(cat1Id);

        mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Cat Dup " + suffix,
                                "slug", "cat-one-" + suffix
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        MvcResult cat2Res = mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", cat1Id,
                                "name", "Cat Two " + suffix,
                                "slug", "cat-two-" + suffix
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long cat2Id = readId(cat2Res);
        createdCategoryIds.add(cat2Id);

        mockMvc.perform(put("/api/v1/admin/categories/{id}", cat2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", cat1Id,
                                "name", "Cat Two " + suffix,
                                "slug", "cat-one-" + suffix
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Category delete blocked while child category exists
        mockMvc.perform(delete("/api/v1/admin/categories/{id}", cat1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Duplicate brand name (case-insensitive) on POST and PUT
        MvcResult brand1Res = mockMvc.perform(post("/api/v1/admin/brands")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "MochiBrand-" + suffix
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long brand1Id = readId(brand1Res);
        createdBrandIds.add(brand1Id);

        mockMvc.perform(post("/api/v1/admin/brands")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "mochibrand-" + suffix
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        MvcResult brand2Res = mockMvc.perform(post("/api/v1/admin/brands")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "SecondBrand-" + suffix
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long brand2Id = readId(brand2Res);
        createdBrandIds.add(brand2Id);

        mockMvc.perform(put("/api/v1/admin/brands/{id}", brand2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "MOCHIBRAND-" + suffix
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Duplicate product slug on POST & PUT, and category delete conflict when product exists
        Product p1 = createFixtureProduct(
                categoryRepository.findById(cat2Id).orElseThrow(),
                brandRepository.findById(brand1Id).orElseThrow(),
                "prod-one-" + suffix
        );
        Product p2 = createFixtureProduct(
                categoryRepository.findById(cat2Id).orElseThrow(),
                brandRepository.findById(brand1Id).orElseThrow(),
                "prod-two-" + suffix
        );

        // Category cat2 has products -> 409 CONFLICT
        mockMvc.perform(delete("/api/v1/admin/categories/{id}", cat2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        mockMvc.perform(post("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", cat2Id,
                                "name", "Dup Slug Product",
                                "slug", p1.getSlug(),
                                "targetSpecies", "DOG",
                                "targetAgeGroup", "ADULT"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        mockMvc.perform(put("/api/v1/admin/products/{id}", p2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", cat2Id,
                                "name", "Dup Slug Update",
                                "slug", p1.getSlug(),
                                "targetSpecies", "DOG",
                                "targetAgeGroup", "ADULT"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Duplicate variant SKU on POST & PUT
        ProductVariant v1 = productVariantRepository.findByProductIdOrderByIdAsc(p1.getId()).getFirst();
        ProductVariant v2 = productVariantRepository.findByProductIdOrderByIdAsc(p2.getId()).getFirst();

        mockMvc.perform(post("/api/v1/admin/products/{id}/variants", p2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sku", v1.getSku(),
                                "name", "Dup SKU",
                                "price", 100_000L
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        mockMvc.perform(put("/api/v1/admin/variants/{id}", v2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sku", v1.getSku(),
                                "name", "Dup SKU",
                                "price", 100_000L
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CONFLICT"));

        // Empty leaf category CAN be deleted by ADMIN
        MvcResult emptyCatRes = mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Empty Leaf " + suffix,
                                "slug", "empty-leaf-" + suffix
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long emptyCatId = readId(emptyCatRes);

        mockMvc.perform(delete("/api/v1/admin/categories/{id}", emptyCatId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        assertThat(categoryRepository.findById(emptyCatId)).isEmpty();
    }

    @Test
    void validationErrors_categoryCyclesInvalidUrlsAndAllergenTags_return400() throws Exception {
        String salesToken = issueUserToken("sales.validation@petcare.local", UserRole.SALES);
        String suffix = String.valueOf(System.nanoTime());

        MvcResult catARes = mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Cycle A " + suffix,
                                "slug", "cycle-a-" + suffix
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long catAId = readId(catARes);
        createdCategoryIds.add(catAId);

        MvcResult catBRes = mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", catAId,
                                "name", "Cycle B " + suffix,
                                "slug", "cycle-b-" + suffix
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long catBId = readId(catBRes);
        createdCategoryIds.add(catBId);

        // Self-parent -> 400
        mockMvc.perform(put("/api/v1/admin/categories/{id}", catAId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", catAId,
                                "name", "Cycle A",
                                "slug", "cycle-a-" + suffix
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Cycle A -> B -> A -> 400
        mockMvc.perform(put("/api/v1/admin/categories/{id}", catAId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", catBId,
                                "name", "Cycle A",
                                "slug", "cycle-a-" + suffix
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Non-existent parentId -> 404
        mockMvc.perform(post("/api/v1/admin/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentId", 999_999_999L,
                                "name", "Missing Parent",
                                "slug", "missing-parent-" + suffix
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Invalid brand logoUrl -> 400
        mockMvc.perform(post("/api/v1/admin/brands")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Bad Logo Brand " + suffix,
                                "logoUrl", "ftp://invalid.example.com/logo.png"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Unknown allergenTag -> 400
        mockMvc.perform(post("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", catAId,
                                "name", "Bad Allergen Product " + suffix,
                                "slug", "bad-allergen-" + suffix,
                                "targetSpecies", "DOG",
                                "targetAgeGroup", "ADULT",
                                "allergenTags", List.of("PEANUT")
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        // Invalid product image URL -> 400
        Product fixture = createFixtureProduct(
                categoryRepository.findById(catAId).orElseThrow(),
                null,
                "bad-image-prod-" + suffix
        );
        mockMvc.perform(post("/api/v1/admin/products/{id}/images", fixture.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + salesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "url", "javascript:alert(1)",
                                "sortOrder", 0
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void adminSoftDelete_excludesProductFromPublicAndAdminListings() throws Exception {
        String adminToken = issueUserToken("admin.delete@petcare.local", UserRole.ADMIN);
        Category cat = categoryRepository.findBySlug("thuc-an-cho-cho").orElseThrow();
        Brand brand = brandRepository.findByNameIgnoreCase("Royal Canin").orElseThrow();
        String suffix = String.valueOf(System.nanoTime());
        Product fixture = createFixtureProduct(cat, brand, "soft-delete-target-" + suffix);

        mockMvc.perform(delete("/api/v1/admin/products/{id}", fixture.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        Product reloaded = productRepository.findById(fixture.getId()).orElseThrow();
        assertThat(reloaded.getDeletedAt()).isNotNull();

        // Excluded from public listing & detail
        mockMvc.perform(get("/api/v1/products/{slug}", fixture.getSlug()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/products").param("q", suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // Excluded from admin listing
        mockMvc.perform(get("/api/v1/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .param("q", suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // Subsequent update returns 404
        mockMvc.perform(put("/api/v1/admin/products/{id}", fixture.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", cat.getId(),
                                "name", "Should 404",
                                "slug", fixture.getSlug(),
                                "targetSpecies", "DOG",
                                "targetAgeGroup", "ADULT"
                        ))))
                .andExpect(status().isNotFound());
    }

    private String issueUserToken(String email, UserRole role) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("SecurePass123!"));
        user.setFullName("Test " + role.name());
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.save(user);
        createdUserIds.add(saved.getId());
        return jwtService.generateAccessToken(saved);
    }

    private Product createFixtureProduct(Category category, Brand brand, String slug) {
        Product product = new Product();
        product.setCategory(category);
        product.setBrand(brand);
        product.setName("Fixture " + slug);
        product.setSlug(slug);
        product.setDescription("Fixture description for " + slug);
        product.setTargetSpecies(TargetSpecies.DOG);
        product.setTargetAgeGroup(TargetAgeGroup.ADULT);
        product.setConsumable(true);
        product.setAllergenTags(List.of());
        product.setStatus(ProductStatus.ACTIVE);
        product = productRepository.saveAndFlush(product);
        createdProductIds.add(product.getId());

        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSku("FIX-" + product.getId() + "-" + System.nanoTime());
        variant.setName("Standard");
        variant.setPrice(120_000L);
        variant.setStockQty(10);
        productVariantRepository.saveAndFlush(variant);

        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setUrl("https://cdn.example.com/fixture.jpg");
        image.setSortOrder(0);
        productImageRepository.saveAndFlush(image);

        return product;
    }

    private long readId(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("id").asLong();
    }
}
