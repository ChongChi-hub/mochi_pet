package com.petcare.catalog.controller;

import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import com.petcare.catalog.dto.BrandResponse;
import com.petcare.catalog.dto.CategoryResponse;
import com.petcare.catalog.dto.ProductDetailResponse;
import com.petcare.catalog.dto.ProductSummaryResponse;
import com.petcare.catalog.service.PublicCatalogService;
import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public unauthenticated storefront REST endpoints for categories, brands, and active products.
 */
@RestController
@RequestMapping("/api/v1")
public class PublicCatalogController {

    private final PublicCatalogService publicCatalogService;

    public PublicCatalogController(PublicCatalogService publicCatalogService) {
        this.publicCatalogService = publicCatalogService;
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> listCategories() {
        return ResponseEntity.ok(ApiResponse.ok(publicCatalogService.listCategories()));
    }

    @GetMapping("/brands")
    public ResponseEntity<ApiResponse<List<BrandResponse>>> listBrands() {
        return ResponseEntity.ok(ApiResponse.ok(publicCatalogService.listBrands()));
    }

    @GetMapping("/products")
    public ResponseEntity<ApiResponse<List<ProductSummaryResponse>>> listProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) TargetSpecies species,
            @RequestParam(required = false) TargetAgeGroup ageGroup,
            @RequestParam(required = false) Long minPrice,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) List<String> excludeAllergens,
            @RequestParam(required = false, defaultValue = "newest") String sort,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<ProductSummaryResponse> result = publicCatalogService.listProducts(
                q,
                categoryId,
                brandId,
                species,
                ageGroup,
                minPrice,
                maxPrice,
                excludeAllergens,
                sort,
                page,
                size
        );
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @GetMapping("/products/{slug}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> getProductBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(ApiResponse.ok(publicCatalogService.getProductBySlug(slug)));
    }
}
