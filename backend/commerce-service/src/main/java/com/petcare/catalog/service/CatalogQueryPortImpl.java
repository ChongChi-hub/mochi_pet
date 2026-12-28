package com.petcare.catalog.service;

import com.petcare.branch.service.StoreBranchService;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.port.CatalogQueryPort;
import com.petcare.voucher.service.VoucherService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Local in-process implementation of {@link CatalogQueryPort} owned by the commerce bounded context.
 */
@Service
public class CatalogQueryPortImpl implements CatalogQueryPort {

    private final ProductVariantRepository productVariantRepository;
    private final PublicCatalogService publicCatalogService;
    private final StoreBranchService storeBranchService;
    private final VoucherService voucherService;

    public CatalogQueryPortImpl(
            ProductVariantRepository productVariantRepository,
            PublicCatalogService publicCatalogService,
            StoreBranchService storeBranchService,
            VoucherService voucherService
    ) {
        this.productVariantRepository = productVariantRepository;
        this.publicCatalogService = publicCatalogService;
        this.storeBranchService = storeBranchService;
        this.voucherService = voucherService;
    }

    @Override
    @Transactional(readOnly = true)
    public long countActiveLowStockVariants(int threshold) {
        return productVariantRepository.countActiveLowStockVariants(threshold);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductCardInfo> listRecentActiveProducts(int limit) {
        return publicCatalogService
                .listProducts(null, null, null, null, null, null, null, null, "newest", 0, limit)
                .getContent()
                .stream()
                .map(p -> new ProductCardInfo(
                        p.id(),
                        p.slug(),
                        p.name(),
                        p.categoryName(),
                        p.brandName(),
                        p.targetSpecies() != null ? p.targetSpecies().name() : null,
                        p.targetAgeGroup() != null ? p.targetAgeGroup().name() : null,
                        p.thumbnailUrl(),
                        p.minPrice(),
                        p.maxPrice(),
                        p.totalStock(),
                        p.averageRating(),
                        p.reviewCount(),
                        p.allergenTags()
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BranchSummaryInfo> listActiveBranches() {
        return storeBranchService.listActiveBranches().stream()
                .map(b -> new BranchSummaryInfo(b.name(), b.isHeadquarters(), b.address(), b.phone()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<VoucherSummaryInfo> listAvailableVouchers() {
        return voucherService.listAvailableVouchers().stream()
                .map(v -> new VoucherSummaryInfo(
                        v.code(),
                        v.name(),
                        v.voucherScope() != null ? v.voucherScope().name() : null,
                        v.discountType() != null ? v.discountType().name() : null,
                        v.discountValue() != null ? v.discountValue() : 0L,
                        v.maxDiscountAmount(),
                        v.minOrderAmount() != null ? v.minOrderAmount() : 0L,
                        v.remainingCount(),
                        v.endsAt()
                ))
                .toList();
    }
}
