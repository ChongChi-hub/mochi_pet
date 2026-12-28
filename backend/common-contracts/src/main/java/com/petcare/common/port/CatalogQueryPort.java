package com.petcare.common.port;

import java.time.Instant;
import java.util.List;

/**
 * Commerce catalog, branch, and voucher read port for engagement and badge services.
 */
public interface CatalogQueryPort {

    long countActiveLowStockVariants(int threshold);

    List<ProductCardInfo> listRecentActiveProducts(int limit);

    List<BranchSummaryInfo> listActiveBranches();

    List<VoucherSummaryInfo> listAvailableVouchers();

    record ProductCardInfo(
            Long id,
            String slug,
            String name,
            String categoryName,
            String brandName,
            String targetSpecies,
            String targetAgeGroup,
            String thumbnailUrl,
            Long minPrice,
            Long maxPrice,
            Integer totalStock,
            Double averageRating,
            Long reviewCount,
            List<String> allergenTags
    ) {
    }

    record BranchSummaryInfo(
            String name,
            boolean isHeadquarters,
            String address,
            String phone
    ) {
    }

    record VoucherSummaryInfo(
            String code,
            String name,
            String voucherType,
            String discountType,
            long discountValue,
            Long maxDiscountAmount,
            long minOrderValue,
            int remainingQty,
            Instant expiresAt
    ) {
    }
}
