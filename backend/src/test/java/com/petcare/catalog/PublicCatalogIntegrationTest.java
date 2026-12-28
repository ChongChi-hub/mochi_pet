package com.petcare.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.catalog.domain.Brand;
import com.petcare.catalog.domain.Category;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductImage;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import com.petcare.catalog.repository.BrandRepository;
import com.petcare.catalog.repository.CategoryRepository;
import com.petcare.catalog.repository.ProductImageRepository;
import com.petcare.catalog.repository.ProductRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.domain.AllergenTag;
import com.petcare.support.AbstractIntegrationTest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class PublicCatalogIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdProductIds = new ArrayList<>();
    private final List<Long> createdCategoryIds = new ArrayList<>();
    private final List<Long> createdBrandIds = new ArrayList<>();

    @AfterEach
    void cleanUpTestData() {
        if (!createdProductIds.isEmpty()) {
            String placeholders = String.join(",", createdProductIds.stream().map(id -> "?").toList());
            Object[] args = createdProductIds.toArray();
            jdbcTemplate.update("DELETE FROM product_images WHERE product_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM product_variants WHERE product_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM products WHERE id IN (" + placeholders + ")", args);
            createdProductIds.clear();
        }
        if (!createdCategoryIds.isEmpty()) {
            List<Long> reversed = new ArrayList<>(createdCategoryIds);
            java.util.Collections.reverse(reversed);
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
    }

    @Test
    void publicCategories_returnsHierarchicalTreeWithoutAuthentication() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(data.size()).isGreaterThanOrEqualTo(3);

        JsonNode foodRoot = findNodeBySlug(data, "thuc-an-thu-cung");
        assertThat(foodRoot).isNotNull();
        assertThat(foodRoot.path("parentId").isNull()).isTrue();
        assertThat(foodRoot.path("children").isArray()).isTrue();

        List<String> foodChildSlugs = new ArrayList<>();
        for (JsonNode child : foodRoot.path("children")) {
            foodChildSlugs.add(child.path("slug").asText());
            assertThat(child.path("parentId").asLong()).isEqualTo(foodRoot.path("id").asLong());
        }
        assertThat(foodChildSlugs).contains("thuc-an-cho-cho", "thuc-an-cho-meo");

        JsonNode careRoot = findNodeBySlug(data, "cham-soc-ve-sinh");
        assertThat(careRoot).isNotNull();
        assertThat(findNodeBySlug(careRoot.path("children"), "sua-tam-duong-long")).isNotNull();
    }

    @Test
    void publicBrands_returnsAllBrandsOrderedByNameWithoutAuthentication() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(data.size()).isGreaterThanOrEqualTo(6);

        List<String> names = new ArrayList<>();
        for (JsonNode brand : data) {
            names.add(brand.path("name").asText());
            assertThat(brand.path("id").asLong()).isPositive();
            assertThat(brand.has("logoUrl")).isTrue();
        }
        assertThat(names).isSortedAccordingTo(String::compareToIgnoreCase);
        assertThat(names).contains("Me-O", "Mochi Pet Studio", "Royal Canin", "SOS", "SmartHeart", "Whiskas");
    }

    @Test
    void publicProducts_supportsFtsCategoryHierarchyBrandSpeciesAgePriceAndSorting() throws Exception {
        Category foodRoot = categoryRepository.findBySlug("thuc-an-thu-cung").orElseThrow();
        Category dogFoodCategory = categoryRepository.findBySlug("thuc-an-cho-cho").orElseThrow();
        Brand royalCanin = brandRepository.findByNameIgnoreCase("Royal Canin").orElseThrow();

        // Default list + pagination + batch loaded variants/images
        MvcResult listResult = mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.meta.page").value(0))
                .andExpect(jsonPath("$.meta.size").value(20))
                .andReturn();

        JsonNode listBody = objectMapper.readTree(listResult.getResponse().getContentAsString());
        assertThat(listBody.path("meta").path("total").asLong()).isGreaterThanOrEqualTo(50L);
        assertThat(listBody.path("data").size()).isEqualTo(20);
        JsonNode firstItem = listBody.path("data").get(0);
        assertThat(firstItem.path("variants").isArray()).isTrue();
        assertThat(firstItem.path("variants").size()).isPositive();
        assertThat(firstItem.path("images").isArray()).isTrue();
        assertThat(firstItem.path("thumbnailUrl").asText()).isNotBlank();

        // FTS query
        mockMvc.perform(get("/api/v1/products").param("q", "Poodle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.slug=='hat-royal-canin-poodle-adult')]").exists());

        // Parent category includes child categories
        MvcResult parentCategoryResult = mockMvc.perform(get("/api/v1/products")
                        .param("categoryId", String.valueOf(foodRoot.getId()))
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode parentCatData = objectMapper.readTree(parentCategoryResult.getResponse().getContentAsString()).path("data");
        List<String> parentCatSlugs = extractSlugs(parentCatData);
        assertThat(parentCatSlugs).contains(
                "men-vi-sinh-tieu-hoa-mochi-probiotic",
                "hat-royal-canin-poodle-adult",
                "hat-royal-canin-indoor-27-meo-trong-nha"
        );

        // Child category + brand filter
        MvcResult brandChildResult = mockMvc.perform(get("/api/v1/products")
                        .param("categoryId", String.valueOf(dogFoodCategory.getId()))
                        .param("brandId", String.valueOf(royalCanin.getId())))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode brandChildData = objectMapper.readTree(brandChildResult.getResponse().getContentAsString()).path("data");
        assertThat(brandChildData.size()).isEqualTo(4);
        for (JsonNode product : brandChildData) {
            assertThat(product.path("categoryId").asLong()).isEqualTo(dogFoodCategory.getId());
            assertThat(product.path("brandId").asLong()).isEqualTo(royalCanin.getId());
        }

        // Species filter (DOG matches DOG or ALL, never CAT)
        MvcResult dogResult = mockMvc.perform(get("/api/v1/products")
                        .param("species", "DOG")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode dogData = objectMapper.readTree(dogResult.getResponse().getContentAsString()).path("data");
        assertThat(dogData.size()).isPositive();
        for (JsonNode product : dogData) {
            assertThat(product.path("targetSpecies").asText()).isIn("DOG", "ALL");
        }

        // Age group filter (PUPPY_KITTEN matches PUPPY_KITTEN or ALL)
        MvcResult puppyResult = mockMvc.perform(get("/api/v1/products")
                        .param("ageGroup", "PUPPY_KITTEN")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode puppyData = objectMapper.readTree(puppyResult.getResponse().getContentAsString()).path("data");
        assertThat(puppyData.size()).isPositive();
        for (JsonNode product : puppyData) {
            assertThat(product.path("targetAgeGroup").asText()).isIn("PUPPY_KITTEN", "ALL");
        }

        // Price range filter
        MvcResult priceRangeResult = mockMvc.perform(get("/api/v1/products")
                        .param("minPrice", "500000")
                        .param("maxPrice", "700000")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode priceRangeData = objectMapper.readTree(priceRangeResult.getResponse().getContentAsString()).path("data");
        assertThat(priceRangeData.size()).isPositive();
        for (JsonNode product : priceRangeData) {
            boolean hasVariantInRange = false;
            for (JsonNode variant : product.path("variants")) {
                long price = variant.path("price").asLong();
                if (price >= 500_000L && price <= 700_000L) {
                    hasVariantInRange = true;
                    break;
                }
            }
            assertThat(hasVariantInRange).isTrue();
        }

        // Sort price_asc
        MvcResult priceAscResult = mockMvc.perform(get("/api/v1/products")
                        .param("sort", "price_asc")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode priceAscData = objectMapper.readTree(priceAscResult.getResponse().getContentAsString()).path("data");
        List<Long> ascPrices = new ArrayList<>();
        for (JsonNode product : priceAscData) {
            ascPrices.add(product.path("minPrice").asLong());
        }
        assertThat(ascPrices).isSorted();

        // Sort price_desc
        MvcResult priceDescResult = mockMvc.perform(get("/api/v1/products")
                        .param("sort", "price_desc")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode priceDescData = objectMapper.readTree(priceDescResult.getResponse().getContentAsString()).path("data");
        List<Long> descPrices = new ArrayList<>();
        for (JsonNode product : priceDescData) {
            descPrices.add(product.path("minPrice").asLong());
        }
        assertThat(descPrices).isSortedAccordingTo((a, b) -> Long.compare(b, a));

        // Sort name_asc with deterministic ASCII-prefixed fixtures
        Product aaaProduct = createFixtureProduct(
                dogFoodCategory,
                royalCanin,
                "AAA Test Alphabet First",
                "aaa-test-alphabet-first-" + System.nanoTime(),
                true,
                List.of(),
                ProductStatus.ACTIVE,
                null,
                100_000L
        );
        Product zzzProduct = createFixtureProduct(
                dogFoodCategory,
                royalCanin,
                "ZZZ Test Alphabet Last",
                "zzz-test-alphabet-last-" + System.nanoTime(),
                true,
                List.of(),
                ProductStatus.ACTIVE,
                null,
                200_000L
        );

        MvcResult nameAscResult = mockMvc.perform(get("/api/v1/products")
                        .param("q", "Alphabet")
                        .param("sort", "name_asc"))
                .andExpect(status().isOk())
                .andReturn();
        List<String> sortedSlugs = extractSlugs(
                objectMapper.readTree(nameAscResult.getResponse().getContentAsString()).path("data")
        );
        assertThat(sortedSlugs).containsExactly(aaaProduct.getSlug(), zzzProduct.getSlug());

        // Page and size clamping
        mockMvc.perform(get("/api/v1/products")
                        .param("page", "-5")
                        .param("size", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.page").value(0))
                .andExpect(jsonPath("$.meta.size").value(100));

        mockMvc.perform(get("/api/v1/products")
                        .param("size", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.size").value(1));

        // Out-of-range page preserves meta.total > 0 with empty data
        MvcResult outOfRangeResult = mockMvc.perform(get("/api/v1/products")
                        .param("page", "99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.page").value(99))
                .andExpect(jsonPath("$.data.length()").value(0))
                .andReturn();
        JsonNode outOfRangeMeta = objectMapper.readTree(outOfRangeResult.getResponse().getContentAsString()).path("meta");
        assertThat(outOfRangeMeta.path("total").asLong()).isGreaterThanOrEqualTo(50L);
    }

    @Test
    void publicProducts_excludeAllergensFiltersConsumablesAndKeepsNonConsumables() throws Exception {
        Category accessoryCategory = categoryRepository.findBySlug("phu-kien-do-choi").orElseThrow();
        Category dogFoodCategory = categoryRepository.findBySlug("thuc-an-cho-cho").orElseThrow();
        Brand mochiBrand = brandRepository.findByNameIgnoreCase("Mochi Pet Studio").orElseThrow();

        // Non-consumable product should remain visible even if excludeAllergens=CHICKEN is set
        Product nonConsumable = createFixtureProduct(
                accessoryCategory,
                mochiBrand,
                "Phụ Kiện Vòng Cổ Test",
                "phu-kien-vong-co-test-" + System.nanoTime(),
                false,
                List.of(AllergenTag.CHICKEN.name()),
                ProductStatus.ACTIVE,
                null,
                99_000L
        );

        // Consumable with CHICKEN should be excluded
        Product chickenConsumable = createFixtureProduct(
                dogFoodCategory,
                mochiBrand,
                "Thức Ăn Gà Test Allergen",
                "thuc-an-ga-test-allergen-" + System.nanoTime(),
                true,
                List.of(AllergenTag.CHICKEN.name()),
                ProductStatus.ACTIVE,
                null,
                150_000L
        );

        MvcResult result = mockMvc.perform(get("/api/v1/products")
                        .param("excludeAllergens", "chicken,fish")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        List<String> slugs = extractSlugs(data);
        assertThat(slugs).doesNotContain(
                "hat-royal-canin-poodle-adult",
                "hat-mochi-grain-free-ca-hoi-khoai-lang-cho",
                chickenConsumable.getSlug()
        );
        assertThat(slugs).contains(
                "pate-mochi-thit-bo-ham-rau-cu-cho-cho",
                "sua-tam-sos-do-cho-long-nau-do",
                nonConsumable.getSlug()
        );
    }

    @Test
    void publicProducts_returns400ForInvalidExcludeAllergensOrInvalidSortOrInvalidPriceRange() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("excludeAllergens", "CHICKEN,PEANUT"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(get("/api/v1/products")
                        .param("sort", "best_selling"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));

        mockMvc.perform(get("/api/v1/products")
                        .param("minPrice", "500000")
                        .param("maxPrice", "100000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void publicProductsAndProductDetail_excludeHiddenAndSoftDeletedProducts() throws Exception {
        Category dogFoodCategory = categoryRepository.findBySlug("thuc-an-cho-cho").orElseThrow();
        Brand mochiBrand = brandRepository.findByNameIgnoreCase("Mochi Pet Studio").orElseThrow();

        Product hiddenProduct = createFixtureProduct(
                dogFoodCategory,
                mochiBrand,
                "Sản Phẩm Ẩn Test",
                "san-pham-an-test-" + System.nanoTime(),
                true,
                List.of(),
                ProductStatus.HIDDEN,
                null,
                120_000L
        );

        Product deletedProduct = createFixtureProduct(
                dogFoodCategory,
                mochiBrand,
                "Sản Phẩm Đã Xóa Test",
                "san-pham-da-xoa-test-" + System.nanoTime(),
                true,
                List.of(),
                ProductStatus.ACTIVE,
                Instant.now(),
                130_000L
        );

        MvcResult listResult = mockMvc.perform(get("/api/v1/products")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andReturn();
        List<String> slugs = extractSlugs(
                objectMapper.readTree(listResult.getResponse().getContentAsString()).path("data")
        );
        assertThat(slugs).doesNotContain(hiddenProduct.getSlug(), deletedProduct.getSlug());

        mockMvc.perform(get("/api/v1/products/{slug}", hiddenProduct.getSlug()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(get("/api/v1/products/{slug}", deletedProduct.getSlug()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        mockMvc.perform(get("/api/v1/products/{slug}", "non-existent-slug-xyz"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void publicProductDetail_returnsFullActiveProductWithOrderedVariantsAndImages() throws Exception {
        mockMvc.perform(get("/api/v1/products/{slug}", "hat-royal-canin-poodle-adult"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.slug").value("hat-royal-canin-poodle-adult"))
                .andExpect(jsonPath("$.data.name").value("Hạt Royal Canin Poodle Adult"))
                .andExpect(jsonPath("$.data.brandName").value("Royal Canin"))
                .andExpect(jsonPath("$.data.categorySlug").value("thuc-an-cho-cho"))
                .andExpect(jsonPath("$.data.targetSpecies").value("DOG"))
                .andExpect(jsonPath("$.data.targetAgeGroup").value("ADULT"))
                .andExpect(jsonPath("$.data.isConsumable").value(true))
                .andExpect(jsonPath("$.data.minPrice").value(165000))
                .andExpect(jsonPath("$.data.maxPrice").value(445000))
                .andExpect(jsonPath("$.data.variants.length()").value(2))
                .andExpect(jsonPath("$.data.variants[0].sku").value("MOCHI-001"))
                .andExpect(jsonPath("$.data.variants[1].sku").value("MOCHI-002"))
                .andExpect(jsonPath("$.data.images.length()").value(1))
                .andExpect(jsonPath("$.data.images[0].sortOrder").value(0));

        Category dogFoodCategory = categoryRepository.findBySlug("thuc-an-cho-cho").orElseThrow();
        Brand royalCanin = brandRepository.findByNameIgnoreCase("Royal Canin").orElseThrow();
        Product multiImageProduct = createFixtureProduct(
                dogFoodCategory,
                royalCanin,
                "Sản Phẩm Nhiều Ảnh",
                "san-pham-nhieu-anh-" + System.nanoTime(),
                true,
                List.of(),
                ProductStatus.ACTIVE,
                null,
                190_000L
        );
        ProductImage secondImage = new ProductImage();
        secondImage.setProduct(multiImageProduct);
        secondImage.setUrl("/images/photo-f59315584-1280.jpg");
        secondImage.setSortOrder(2);
        productImageRepository.saveAndFlush(secondImage);

        ProductImage firstInsertedLater = new ProductImage();
        firstInsertedLater.setProduct(multiImageProduct);
        firstInsertedLater.setUrl("/images/photo-f31406612.jpg");
        firstInsertedLater.setSortOrder(1);
        productImageRepository.saveAndFlush(firstInsertedLater);

        mockMvc.perform(get("/api/v1/products/{slug}", multiImageProduct.getSlug()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.images.length()").value(3))
                .andExpect(jsonPath("$.data.images[0].sortOrder").value(0))
                .andExpect(jsonPath("$.data.images[1].sortOrder").value(1))
                .andExpect(jsonPath("$.data.images[1].url").value("/images/photo-f31406612.jpg"))
                .andExpect(jsonPath("$.data.images[2].sortOrder").value(2))
                .andExpect(jsonPath("$.data.images[2].url").value("/images/photo-f59315584-1280.jpg"));
    }

    @Test
    void sitemapXml_includesPublicRoutesAndOnlyActiveNonDeletedProducts() throws Exception {
        Category dogFoodCategory = categoryRepository.findBySlug("thuc-an-cho-cho").orElseThrow();
        Brand royalCanin = brandRepository.findByNameIgnoreCase("Royal Canin").orElseThrow();

        String hiddenSlug = "sitemap-hidden-" + System.nanoTime();
        createFixtureProduct(
                dogFoodCategory,
                royalCanin,
                "Sản Phẩm Ẩn Sitemap",
                hiddenSlug,
                true,
                List.of(),
                ProductStatus.HIDDEN,
                null,
                120_000L
        );

        String deletedSlug = "sitemap-deleted-" + System.nanoTime();
        createFixtureProduct(
                dogFoodCategory,
                royalCanin,
                "Sản Phẩm Đã Xóa Sitemap",
                deletedSlug,
                true,
                List.of(),
                ProductStatus.ACTIVE,
                Instant.now(),
                120_000L
        );

        MvcResult result = mockMvc.perform(get("/sitemap.xml"))
                .andExpect(status().isOk())
                .andReturn();

        String contentType = result.getResponse().getContentType();
        String body = result.getResponse().getContentAsString();
        assertThat(contentType).contains("application/xml");
        assertThat(body).contains("<loc>https://mochipet.local/</loc>");
        assertThat(body).contains("<loc>https://mochipet.local/products</loc>");
        assertThat(body).contains("<loc>https://mochipet.local/services</loc>");
        assertThat(body).contains("/products/hat-royal-canin-poodle-adult</loc>");
        assertThat(body).doesNotContain(hiddenSlug);
        assertThat(body).doesNotContain(deletedSlug);
    }

    private Product createFixtureProduct(
            Category category,
            Brand brand,
            String name,
            String slug,
            boolean isConsumable,
            List<String> allergenTags,
            ProductStatus status,
            Instant deletedAt,
            long price
    ) {
        Product product = new Product();
        product.setCategory(category);
        product.setBrand(brand);
        product.setName(name);
        product.setSlug(slug);
        product.setDescription("Mô tả kiểm thử cho " + name);
        product.setTargetSpecies(TargetSpecies.DOG);
        product.setTargetAgeGroup(TargetAgeGroup.ADULT);
        product.setConsumable(isConsumable);
        product.setAllergenTags(allergenTags);
        product.setIngredients("Thành phần kiểm thử");
        product.setStatus(status);
        product.setDeletedAt(deletedAt);
        product = productRepository.saveAndFlush(product);
        createdProductIds.add(product.getId());

        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSku("TEST-" + product.getId() + "-" + System.nanoTime());
        variant.setName("Gói test");
        variant.setPrice(price);
        variant.setStockQty(10);
        productVariantRepository.saveAndFlush(variant);

        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setUrl("/images/photo-f31382266.jpg");
        image.setSortOrder(0);
        productImageRepository.saveAndFlush(image);

        return product;
    }

    private JsonNode findNodeBySlug(JsonNode arrayNode, String slug) {
        for (JsonNode node : arrayNode) {
            if (slug.equals(node.path("slug").asText())) {
                return node;
            }
        }
        return null;
    }

    private List<String> extractSlugs(JsonNode arrayNode) {
        List<String> slugs = new ArrayList<>();
        for (JsonNode node : arrayNode) {
            slugs.add(node.path("slug").asText());
        }
        return slugs;
    }
}
