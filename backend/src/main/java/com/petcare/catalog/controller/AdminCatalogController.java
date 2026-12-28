package com.petcare.catalog.controller;

import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.dto.AdminBrandRequest;
import com.petcare.catalog.dto.AdminCategoryRequest;
import com.petcare.catalog.dto.AdminCreateVariantRequest;
import com.petcare.catalog.dto.AdminProductImageRequest;
import com.petcare.catalog.dto.AdminProductRequest;
import com.petcare.catalog.dto.AdminProductResponse;
import com.petcare.catalog.dto.AdminProductStatusRequest;
import com.petcare.catalog.dto.AdminUpdateVariantRequest;
import com.petcare.catalog.dto.BrandResponse;
import com.petcare.catalog.dto.CategoryResponse;
import com.petcare.catalog.dto.ProductImageResponse;
import com.petcare.catalog.dto.ProductVariantResponse;
import com.petcare.catalog.service.AdminCatalogService;
import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin and sales REST endpoints for managing categories, brands, products, variants, and images.
 */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
public class AdminCatalogController {

    private final AdminCatalogService adminCatalogService;

    public AdminCatalogController(AdminCatalogService adminCatalogService) {
        this.adminCatalogService = adminCatalogService;
    }

    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(
            @Valid @RequestBody AdminCategoryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(adminCatalogService.createCategory(request)));
    }

    @PutMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody AdminCategoryRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminCatalogService.updateCategory(id, request)));
    }

    @DeleteMapping("/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(@PathVariable Long id) {
        adminCatalogService.deleteCategory(id);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PostMapping("/brands")
    public ResponseEntity<ApiResponse<BrandResponse>> createBrand(
            @Valid @RequestBody AdminBrandRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(adminCatalogService.createBrand(request)));
    }

    @PutMapping("/brands/{id}")
    public ResponseEntity<ApiResponse<BrandResponse>> updateBrand(
            @PathVariable Long id,
            @Valid @RequestBody AdminBrandRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminCatalogService.updateBrand(id, request)));
    }

    @GetMapping("/products")
    public ResponseEntity<ApiResponse<List<AdminProductResponse>>> listProducts(
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<AdminProductResponse> result = adminCatalogService.listProducts(status, q, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @PostMapping("/products")
    public ResponseEntity<ApiResponse<AdminProductResponse>> createProduct(
            @Valid @RequestBody AdminProductRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(adminCatalogService.createProduct(request)));
    }

    @PutMapping("/products/{id}")
    public ResponseEntity<ApiResponse<AdminProductResponse>> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody AdminProductRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminCatalogService.updateProduct(id, request)));
    }

    @DeleteMapping("/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable Long id) {
        adminCatalogService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PutMapping("/products/{id}/status")
    public ResponseEntity<ApiResponse<AdminProductResponse>> updateProductStatus(
            @PathVariable Long id,
            @Valid @RequestBody AdminProductStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminCatalogService.updateProductStatus(id, request)));
    }

    @PostMapping("/products/{id}/variants")
    public ResponseEntity<ApiResponse<ProductVariantResponse>> createVariant(
            @PathVariable Long id,
            @Valid @RequestBody AdminCreateVariantRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(adminCatalogService.createVariant(id, request, principal)));
    }

    @PutMapping("/variants/{id}")
    public ResponseEntity<ApiResponse<ProductVariantResponse>> updateVariant(
            @PathVariable Long id,
            @Valid @RequestBody AdminUpdateVariantRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminCatalogService.updateVariant(id, request)));
    }

    @PostMapping("/products/{id}/images")
    public ResponseEntity<ApiResponse<ProductImageResponse>> addProductImage(
            @PathVariable Long id,
            @Valid @RequestBody AdminProductImageRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(adminCatalogService.addProductImage(id, request)));
    }

    @DeleteMapping("/products/{id}/images/{imageId}")
    public ResponseEntity<ApiResponse<Void>> deleteProductImage(
            @PathVariable Long id,
            @PathVariable Long imageId
    ) {
        adminCatalogService.deleteProductImage(id, imageId);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
