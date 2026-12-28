package com.petcare.catalog.dto;

import com.petcare.catalog.domain.ProductImage;
import java.util.List;

/**
 * Ordered product image representation for storefront catalog responses.
 */
public record ProductImageResponse(
        Long id,
        String url,
        Integer sortOrder
) {
    public static ProductImageResponse from(ProductImage image) {
        return new ProductImageResponse(image.getId(), image.getUrl(), image.getSortOrder());
    }

    public static List<ProductImageResponse> fromList(List<ProductImage> images) {
        return images.stream().map(ProductImageResponse::from).toList();
    }
}
