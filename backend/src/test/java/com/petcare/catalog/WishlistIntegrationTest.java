package com.petcare.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.petcare.catalog.domain.Category;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import com.petcare.catalog.repository.CategoryRepository;
import com.petcare.catalog.repository.ProductRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.common.security.JwtService;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class WishlistIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private ProductVariantRepository productVariantRepository;
    @Autowired
    private JwtService jwtService;

    @Test
    void customerCanToggleViewAndRemoveWishlistItems() throws Exception {
        User customer = new User();
        customer.setEmail("wishlist-customer@mochipet.local");
        customer.setFullName("Khách Yêu Thích");
        customer.setPasswordHash("hashed");
        customer.setRole(UserRole.CUSTOMER);
        customer.setStatus(UserStatus.ACTIVE);
        customer = userRepository.save(customer);

        Category cat = new Category();
        cat.setName("Pate Wishlist Test");
        cat.setSlug("pate-wishlist-test-" + System.nanoTime());
        cat = categoryRepository.save(cat);

        Product product = new Product();
        product.setCategory(cat);
        product.setName("Pate Cá Hồi Mochi Wishlist");
        product.setSlug("pate-ca-hoi-mochi-wishlist-" + System.nanoTime());
        product.setTargetSpecies(TargetSpecies.CAT);
        product.setTargetAgeGroup(TargetAgeGroup.ADULT);
        product.setConsumable(true);
        product.setStatus(ProductStatus.ACTIVE);
        product = productRepository.save(product);

        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSku("WL-PATE-" + System.nanoTime());
        variant.setName("Lon 400g");
        variant.setPrice(55000L);
        variant.setStockQty(20);
        productVariantRepository.save(variant);

        String token = jwtService.generateAccessToken(customer);

        // Toggle ON
        mockMvc.perform(post("/api/v1/wishlist/" + product.getId() + "/toggle")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.wishlisted").value(true))
                .andExpect(jsonPath("$.data.productIds[0]").value(product.getId()));

        // Fetch full wishlist
        mockMvc.perform(get("/api/v1/wishlist")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("Pate Cá Hồi Mochi Wishlist"));

        // Fetch IDs
        mockMvc.perform(get("/api/v1/wishlist/ids")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0]").value(product.getId()));

        // Remove via DELETE
        mockMvc.perform(delete("/api/v1/wishlist/" + product.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.wishlisted").value(false))
                .andExpect(jsonPath("$.data.productIds.length()").value(0));
    }
}
