package com.petcare.catalog.service;

import com.petcare.catalog.domain.InventoryMovement;
import com.petcare.catalog.domain.InventoryMovementReason;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.dto.InventoryAdjustRequest;
import com.petcare.catalog.dto.InventoryImportRequest;
import com.petcare.catalog.dto.InventoryItemResponse;
import com.petcare.catalog.dto.InventoryMovementResponse;
import com.petcare.catalog.repository.InventoryMovementRepository;
import com.petcare.catalog.repository.InventorySearchRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.user.domain.User;
import com.petcare.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Admin and sales inventory management service with pessimistic locking and immutable audit ledger.
 */
@Service
public class InventoryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ProductVariantRepository productVariantRepository;
    private final InventoryMovementRepository inventoryMovementRepository;
    private final InventorySearchRepository inventorySearchRepository;
    private final UserRepository userRepository;

    public InventoryService(
            ProductVariantRepository productVariantRepository,
            InventoryMovementRepository inventoryMovementRepository,
            InventorySearchRepository inventorySearchRepository,
            UserRepository userRepository
    ) {
        this.productVariantRepository = productVariantRepository;
        this.inventoryMovementRepository = inventoryMovementRepository;
        this.inventorySearchRepository = inventorySearchRepository;
        this.userRepository = userRepository;
    }

    /**
     * Lists inventory variants for non-deleted products, optionally filtered by low-stock threshold or query text.
     */
    @Transactional(readOnly = true)
    public Page<InventoryItemResponse> listInventory(
            Integer lowStockThreshold,
            String query,
            int page,
            int size
    ) {
        if (lowStockThreshold != null && lowStockThreshold < 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Ngưỡng tồn kho thấp phải lớn hơn hoặc bằng 0");
        }
        Pageable pageable = buildPageable(page, size);
        String normalizedQuery = InputValidationSupport.normalizeOptionalText(query);
        return inventorySearchRepository.searchInventory(lowStockThreshold, normalizedQuery, pageable);
    }

    /**
     * Imports positive stock quantity for a variant under a pessimistic row lock and writes an IMPORT ledger entry.
     */
    @Transactional
    public InventoryItemResponse importStock(InventoryImportRequest request, AuthPrincipal principal) {
        String note = InputValidationSupport.normalizeOptionalText(request.note());
        return applyStockMovement(
                request.variantId(),
                request.quantity(),
                InventoryMovementReason.IMPORT,
                note,
                principal
        );
    }

    /**
     * Applies a non-zero manual stock delta under a pessimistic row lock, rejecting negative resulting stock with 409.
     */
    @Transactional
    public InventoryItemResponse adjustStock(InventoryAdjustRequest request, AuthPrincipal principal) {
        if (request.delta() == 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Số lượng điều chỉnh phải khác 0");
        }
        InventoryMovementReason effectiveReason = request.reason() != null
                ? request.reason()
                : InventoryMovementReason.ADJUST;
        if (effectiveReason != InventoryMovementReason.IMPORT && effectiveReason != InventoryMovementReason.ADJUST) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Lý do điều chỉnh phải là IMPORT hoặc ADJUST");
        }
        return applyStockMovement(
                request.variantId(),
                request.delta(),
                effectiveReason,
                request.note().trim(),
                principal
        );
    }

    /**
     * Queries paginated stock movement history for a variant belonging to a non-deleted product, newest first.
     */
    @Transactional(readOnly = true)
    public Page<InventoryMovementResponse> listMovements(Long variantId, int page, int size) {
        findActiveVariant(variantId);
        Pageable pageable = buildPageable(page, size);
        return inventoryMovementRepository
                .findByVariantIdOrderByCreatedAtDescIdDesc(variantId, pageable)
                .map(InventoryMovementResponse::from);
    }

    private InventoryItemResponse applyStockMovement(
            Long variantId,
            int delta,
            InventoryMovementReason reason,
            String note,
            AuthPrincipal principal
    ) {
        ProductVariant variant = findActiveVariantForUpdate(variantId);
        long nextStock = (long) variant.getStockQty() + delta;
        if (nextStock < 0) {
            throw new AppException(ErrorCode.CONFLICT, "Tồn kho không đủ để thực hiện điều chỉnh");
        }
        if (nextStock > Integer.MAX_VALUE) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Số lượng tồn kho sau điều chỉnh vượt quá giới hạn cho phép");
        }

        variant.setStockQty((int) nextStock);
        ProductVariant savedVariant = productVariantRepository.saveAndFlush(variant);

        InventoryMovement movement = new InventoryMovement();
        movement.setVariant(savedVariant);
        movement.setDelta(delta);
        movement.setReason(reason);
        movement.setNote(note);
        movement.setCreatedBy(resolveActor(principal));
        inventoryMovementRepository.save(movement);

        return InventoryItemResponse.from(savedVariant);
    }

    private ProductVariant findActiveVariantForUpdate(Long variantId) {
        ProductVariant variant = productVariantRepository.findByIdForUpdate(variantId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phân loại sản phẩm"));
        ensureProductNotDeleted(variant);
        return variant;
    }

    private ProductVariant findActiveVariant(Long variantId) {
        ProductVariant variant = productVariantRepository.findById(variantId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phân loại sản phẩm"));
        ensureProductNotDeleted(variant);
        return variant;
    }

    private void ensureProductNotDeleted(ProductVariant variant) {
        if (variant.getProduct().getDeletedAt() != null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phân loại sản phẩm");
        }
    }

    private User resolveActor(AuthPrincipal principal) {
        if (principal == null) {
            return null;
        }
        return userRepository.findById(principal.userId()).orElse(null);
    }

    private Pageable buildPageable(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        return PageRequest.of(safePage, safeSize);
    }
}
