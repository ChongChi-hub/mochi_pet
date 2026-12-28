package com.petcare.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import com.petcare.common.domain.AllergenTag;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

class CatalogSchemaMigrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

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
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void flywayAppliesV5AndV6MigrationsAndCreatesCatalogTablesAndIndexes() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("1", "2", "3", "4", "5", "6");

        List<String> tables = jdbcTemplate.queryForList(
                """
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN (
                      'categories',
                      'brands',
                      'products',
                      'product_variants',
                      'product_images',
                      'inventory_movements'
                  )
                """,
                String.class
        );
        assertThat(tables).containsExactlyInAnyOrder(
                "categories",
                "brands",
                "products",
                "product_variants",
                "product_images",
                "inventory_movements"
        );

        List<String> indexes = jdbcTemplate.queryForList(
                """
                SELECT indexname FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexname IN (
                      'idx_products_category_status',
                      'idx_products_search_fts',
                      'idx_products_allergen_tags',
                      'idx_inventory_movements_variant_created'
                  )
                """,
                String.class
        );
        assertThat(indexes).containsExactlyInAnyOrder(
                "idx_products_category_status",
                "idx_products_search_fts",
                "idx_products_allergen_tags",
                "idx_inventory_movements_variant_created"
        );

        String ftsIndexDef = jdbcTemplate.queryForObject(
                """
                SELECT indexdef FROM pg_indexes
                WHERE schemaname = 'public' AND indexname = 'idx_products_search_fts'
                """,
                String.class
        );
        assertThat(ftsIndexDef).containsIgnoringCase("USING gin");

        String allergenIndexDef = jdbcTemplate.queryForObject(
                """
                SELECT indexdef FROM pg_indexes
                WHERE schemaname = 'public' AND indexname = 'idx_products_allergen_tags'
                """,
                String.class
        );
        assertThat(allergenIndexDef).containsIgnoringCase("USING gin");
    }

    @Test
    @Transactional(readOnly = true)
    void v6SeedsCatalogHierarchyFiftyActiveProductsVariantsImagesAndInitialMovements() {
        List<Category> categories = categoryRepository.findAllByOrderByIdAsc();
        assertThat(categories).hasSizeGreaterThanOrEqualTo(6);
        assertThat(categories).anyMatch(category -> category.getParent() != null);

        List<Brand> brands = brandRepository.findAllByOrderByIdAsc();
        assertThat(brands).hasSizeGreaterThanOrEqualTo(6);

        long activeProducts = productRepository.countByStatusAndDeletedAtIsNull(ProductStatus.ACTIVE);
        assertThat(activeProducts).isGreaterThanOrEqualTo(50L);

        long variantCount = productVariantRepository.count();
        assertThat(variantCount).isGreaterThanOrEqualTo(60L);

        long imageCount = productImageRepository.count();
        assertThat(imageCount).isGreaterThanOrEqualTo(50L);

        long movementCount = inventoryMovementRepository.count();
        assertThat(movementCount).isEqualTo(variantCount);

        Integer chickenMatched = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products WHERE allergen_tags @> ARRAY['CHICKEN']::text[] AND deleted_at IS NULL",
                Integer.class
        );
        assertThat(chickenMatched).isNotNull().isPositive();

        Integer ftsMatched = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM products
                WHERE deleted_at IS NULL
                  AND to_tsvector('simple', coalesce(name, '') || ' ' || coalesce(description, ''))
                      @@ plainto_tsquery('simple', 'Royal')
                """,
                Integer.class
        );
        assertThat(ftsMatched).isNotNull().isPositive();

        Integer lowStockVariants = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM product_variants WHERE stock_qty BETWEEN 1 AND 4",
                Integer.class
        );
        assertThat(lowStockVariants).isNotNull().isPositive();
    }

    @Test
    @Transactional
    void catalogEntitiesPersistAllergenTagsVersionAndPessimisticLocking() {
        Category category = categoryRepository.findAllByOrderByIdAsc().getFirst();
        Brand brand = brandRepository.findAllByOrderByIdAsc().getFirst();

        User admin = new User();
        admin.setEmail("catalog.admin@petcare.local");
        admin.setPasswordHash(passwordEncoder.encode("Password123!"));
        admin.setFullName("Catalog Admin");
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin = userRepository.saveAndFlush(admin);

        Product product = new Product();
        product.setCategory(category);
        product.setBrand(brand);
        product.setName("Hạt thử nghiệm Cá hồi");
        product.setSlug("hat-thu-nghiem-ca-hoi");
        product.setDescription("Sản phẩm kiểm thử migration và JPA mapping");
        product.setTargetSpecies(TargetSpecies.CAT);
        product.setTargetAgeGroup(TargetAgeGroup.ADULT);
        product.setConsumable(true);
        product.setAllergenTags(List.of(AllergenTag.FISH.name(), AllergenTag.GRAIN.name()));
        product.setIngredients("Cá hồi, gạo lứt");
        product.setStatus(ProductStatus.ACTIVE);
        product = productRepository.saveAndFlush(product);

        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSku("TEST-SKU-001");
        variant.setName("Túi 1kg");
        variant.setPrice(250_000L);
        variant.setStockQty(12);
        variant = productVariantRepository.saveAndFlush(variant);

        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setUrl("/images/photo-f31382266.jpg");
        image.setSortOrder(0);
        productImageRepository.saveAndFlush(image);

        InventoryMovement movement = new InventoryMovement();
        movement.setVariant(variant);
        movement.setDelta(12);
        movement.setReason(InventoryMovementReason.IMPORT);
        movement.setNote("Nhập kho test");
        movement.setCreatedByUserId(admin.getId());
        inventoryMovementRepository.saveAndFlush(movement);

        Integer initialVersion = variant.getVersion();
        variant.setStockQty(15);
        variant = productVariantRepository.saveAndFlush(variant);
        assertThat(variant.getVersion()).isGreaterThan(initialVersion);

        entityManager.clear();

        Product reloaded = productRepository.findByIdAndDeletedAtIsNull(product.getId()).orElseThrow();
        assertThat(reloaded.getAllergenTags())
                .containsExactly(AllergenTag.FISH.name(), AllergenTag.GRAIN.name());
        assertThat(reloaded.isConsumable()).isTrue();

        ProductVariant lockedVariant = productVariantRepository.findByIdForUpdate(variant.getId()).orElseThrow();
        assertThat(lockedVariant.getStockQty()).isEqualTo(15);

        List<InventoryMovement> movements = inventoryMovementRepository
                .findByVariantIdOrderByCreatedAtDescIdDesc(variant.getId());
        assertThat(movements).hasSize(1);
        assertThat(movements.getFirst().getReason()).isEqualTo(InventoryMovementReason.IMPORT);
        assertThat(movements.getFirst().getCreatedByUserId()).isEqualTo(admin.getId());
    }

    @Test
    void schemaCheckConstraintsRejectInvalidProductVariantAndMovementValues() {
        Long categoryId = jdbcTemplate.queryForObject("SELECT id FROM categories ORDER BY id LIMIT 1", Long.class);
        Long variantId = jdbcTemplate.queryForObject("SELECT id FROM product_variants ORDER BY id LIMIT 1", Long.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO products (category_id, name, slug, target_species, target_age_group)
                VALUES (?, 'Bad Species', 'bad-species-slug', 'BIRD', 'ALL')
                """,
                categoryId
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO products (category_id, name, slug, target_species, target_age_group)
                VALUES (?, 'Bad Age', 'bad-age-slug', 'DOG', 'BABY')
                """,
                categoryId
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO products (category_id, name, slug, target_species, target_age_group, status)
                VALUES (?, 'Bad Status', 'bad-status-slug', 'DOG', 'ALL', 'ARCHIVED')
                """,
                categoryId
        )).isInstanceOf(DataIntegrityViolationException.class);

        Long productId = jdbcTemplate.queryForObject("SELECT id FROM products ORDER BY id LIMIT 1", Long.class);
        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
                VALUES (?, 'BAD-PRICE-SKU', 'Invalid Price', -1, 5)
                """,
                productId
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO product_variants (product_id, sku, name, price, stock_qty)
                VALUES (?, 'BAD-STOCK-SKU', 'Invalid Stock', 10000, -1)
                """,
                productId
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO inventory_movements (variant_id, delta, reason)
                VALUES (?, 0, 'ADJUST')
                """,
                variantId
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                INSERT INTO inventory_movements (variant_id, delta, reason)
                VALUES (?, 1, 'UNKNOWN')
                """,
                variantId
        )).isInstanceOf(DataIntegrityViolationException.class);
    }
}
