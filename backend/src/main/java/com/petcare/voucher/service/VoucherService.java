package com.petcare.voucher.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.voucher.domain.Voucher;
import com.petcare.voucher.domain.VoucherDiscountType;
import com.petcare.voucher.domain.VoucherScope;
import com.petcare.voucher.dto.AdminVoucherRequest;
import com.petcare.voucher.dto.VoucherClaimResult;
import com.petcare.voucher.dto.VoucherPreviewRequest;
import com.petcare.voucher.dto.VoucherPreviewResponse;
import com.petcare.voucher.dto.VoucherResponse;
import com.petcare.voucher.repository.VoucherRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for voucher administration, dual-scope preview, and atomic checkout claim/release.
 */
@Service
public class VoucherService {

    private final VoucherRepository voucherRepository;

    public VoucherService(VoucherRepository voucherRepository) {
        this.voucherRepository = voucherRepository;
    }

    @Transactional(readOnly = true)
    public List<VoucherResponse> listAllVouchers() {
        return voucherRepository.findAllByOrderByCreatedAtDescIdDesc().stream()
                .map(VoucherResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VoucherResponse> listAvailableVouchers() {
        return voucherRepository.findAvailableVouchers(Instant.now()).stream()
                .map(VoucherResponse::from)
                .toList();
    }

    @Transactional
    public VoucherResponse createVoucher(AdminVoucherRequest request) {
        String normalizedCode = normalizeCode(request.code());
        if (voucherRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new AppException(ErrorCode.CONFLICT, "Mã giảm giá đã tồn tại");
        }
        validateVoucherConfiguration(request);

        Voucher voucher = new Voucher();
        boolean active = request.isActive() == null || Boolean.TRUE.equals(request.isActive());
        applyVoucherFields(voucher, normalizedCode, request, active);

        return VoucherResponse.from(voucherRepository.saveAndFlush(voucher));
    }

    @Transactional
    public VoucherResponse updateVoucher(Long id, AdminVoucherRequest request) {
        Voucher voucher = voucherRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phiếu giảm giá"));

        String normalizedCode = normalizeCode(request.code());
        if (voucherRepository.existsByCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
            throw new AppException(ErrorCode.CONFLICT, "Mã giảm giá đã tồn tại");
        }
        validateVoucherConfiguration(request);

        int usedCount = voucher.getUsedCount() != null ? voucher.getUsedCount() : 0;
        if (request.usageLimit() < usedCount) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Giới hạn lượt sử dụng không được nhỏ hơn số lượt đã dùng (" + usedCount + ")"
            );
        }

        boolean active = request.isActive() != null ? Boolean.TRUE.equals(request.isActive()) : voucher.isActive();
        applyVoucherFields(voucher, normalizedCode, request, active);

        return VoucherResponse.from(voucherRepository.saveAndFlush(voucher));
    }

    @Transactional
    public VoucherResponse updateVoucherStatus(Long id, boolean isActive) {
        Voucher voucher = voucherRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phiếu giảm giá"));
        voucher.setActive(isActive);
        return VoucherResponse.from(voucherRepository.saveAndFlush(voucher));
    }

    @Transactional(readOnly = true)
    public VoucherPreviewResponse previewVoucher(VoucherPreviewRequest request) {
        String normalizedCode = normalizeCode(request.code());
        Voucher voucher = voucherRepository.findByCodeIgnoreCase(normalizedCode)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phiếu giảm giá"));

        long shippingFee = request.shippingFee() != null ? Math.max(0L, request.shippingFee()) : 0L;
        long discountAmount = validateAndCalculateDiscount(voucher, request.subtotal(), shippingFee, Instant.now());
        int remaining = Math.max(0, voucher.getUsageLimit() - voucher.getUsedCount());
        return new VoucherPreviewResponse(
                voucher.getCode(),
                voucher.getName(),
                voucher.getVoucherScope(),
                voucher.getDiscountType(),
                discountAmount,
                remaining
        );
    }

    /**
     * Atomically locks an ORDER-scope voucher row, validates eligibility, increments {@code usedCount},
     * and calculates the VND discount against order subtotal.
     */
    @Transactional
    public VoucherClaimResult claimVoucherForOrder(String rawCode, long subtotal, Instant now) {
        return claimVoucherForScope(rawCode, VoucherScope.ORDER, subtotal, 0L, now);
    }

    /**
     * Atomically locks a voucher row for the requested {@link VoucherScope}, validates eligibility
     * and scope compatibility, increments {@code usedCount}, and calculates the VND discount.
     */
    @Transactional
    public VoucherClaimResult claimVoucherForScope(
            String rawCode,
            VoucherScope expectedScope,
            long subtotal,
            long shippingFee,
            Instant now
    ) {
        String normalizedCode = normalizeCode(rawCode);
        Voucher voucher = voucherRepository.findByCodeIgnoreCaseForUpdate(normalizedCode)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phiếu giảm giá"));

        if (voucher.getVoucherScope() != expectedScope) {
            String message = expectedScope == VoucherScope.SHIPPING
                    ? "Mã " + voucher.getCode() + " là mã giảm giá đơn hàng, không thể áp dụng vào ô mã vận chuyển"
                    : "Mã " + voucher.getCode() + " là mã giảm phí vận chuyển, vui lòng áp dụng vào ô mã vận chuyển";
            throw new AppException(ErrorCode.VALIDATION_ERROR, message);
        }

        long discountAmount = validateAndCalculateDiscount(voucher, subtotal, shippingFee, now);
        voucher.setUsedCount(voucher.getUsedCount() + 1);
        Voucher saved = voucherRepository.saveAndFlush(voucher);
        return new VoucherClaimResult(saved, discountAmount);
    }

    /**
     * Releases one claimed usage slot when an order using a voucher is cancelled or expires.
     */
    @Transactional
    public void releaseVoucherFromOrder(Voucher voucher) {
        if (voucher == null || voucher.getId() == null) {
            return;
        }
        voucherRepository.findByIdForUpdate(voucher.getId()).ifPresent(locked -> {
            int currentUsed = locked.getUsedCount() != null ? locked.getUsedCount() : 0;
            locked.setUsedCount(Math.max(0, currentUsed - 1));
            voucherRepository.saveAndFlush(locked);
        });
    }

    private long validateAndCalculateDiscount(Voucher voucher, long subtotal, long shippingFee, Instant now) {
        if (!voucher.isActive()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Phiếu giảm giá hiện không hoạt động");
        }
        if (now.isBefore(voucher.getStartsAt()) || now.isAfter(voucher.getEndsAt())) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Phiếu giảm giá chưa đến thời gian áp dụng hoặc đã hết hạn"
            );
        }
        if (voucher.getUsedCount() >= voucher.getUsageLimit()) {
            throw new AppException(ErrorCode.CONFLICT, "Phiếu giảm giá đã hết lượt sử dụng");
        }
        if (subtotal < voucher.getMinOrderAmount()) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Đơn hàng chưa đạt giá trị tối thiểu (" + voucher.getMinOrderAmount() + "đ) để áp dụng mã"
            );
        }

        long baseAmount = voucher.getVoucherScope() == VoucherScope.SHIPPING
                ? Math.max(0L, shippingFee)
                : Math.max(0L, subtotal);

        long rawDiscount;
        if (voucher.getDiscountType() == VoucherDiscountType.FREE_SHIP) {
            rawDiscount = baseAmount;
            if (voucher.getMaxDiscountAmount() != null) {
                rawDiscount = Math.min(rawDiscount, voucher.getMaxDiscountAmount());
            }
        } else if (voucher.getDiscountType() == VoucherDiscountType.PERCENT) {
            rawDiscount = BigDecimal.valueOf(baseAmount)
                    .multiply(BigDecimal.valueOf(voucher.getDiscountValue()))
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR)
                    .longValue();
            if (voucher.getMaxDiscountAmount() != null) {
                rawDiscount = Math.min(rawDiscount, voucher.getMaxDiscountAmount());
            }
        } else {
            rawDiscount = voucher.getDiscountValue();
        }
        return Math.max(0L, Math.min(baseAmount, rawDiscount));
    }

    private void validateVoucherConfiguration(AdminVoucherRequest request) {
        VoucherScope scope = resolveScope(request.voucherScope());
        if (scope == VoucherScope.ORDER && request.discountType() == VoucherDiscountType.FREE_SHIP) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Mã giảm giá đơn hàng không hỗ trợ loại miễn phí vận chuyển"
            );
        }
        if (request.discountType() != VoucherDiscountType.FREE_SHIP) {
            if (request.discountValue() == null || request.discountValue() <= 0L) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Giá trị giảm phải lớn hơn 0");
            }
            if (request.discountType() == VoucherDiscountType.PERCENT && request.discountValue() > 100L) {
                throw new AppException(
                        ErrorCode.VALIDATION_ERROR,
                        "Phần trăm giảm giá không được vượt quá 100%"
                );
            }
        }
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Thời gian kết thúc phải sau thời gian bắt đầu"
            );
        }
    }

    private void applyVoucherFields(
            Voucher voucher,
            String normalizedCode,
            AdminVoucherRequest request,
            boolean isActive
    ) {
        VoucherScope scope = resolveScope(request.voucherScope());
        voucher.setCode(normalizedCode);
        voucher.setName(request.name().trim());
        voucher.setDescription(InputValidationSupport.normalizeOptionalText(request.description()));
        voucher.setVoucherScope(scope);
        voucher.setDiscountType(request.discountType());
        voucher.setDiscountValue(
                request.discountType() == VoucherDiscountType.FREE_SHIP ? 0L : request.discountValue()
        );
        voucher.setMaxDiscountAmount(
                request.discountType() == VoucherDiscountType.PERCENT
                        || request.discountType() == VoucherDiscountType.FREE_SHIP
                        ? request.maxDiscountAmount()
                        : null
        );
        voucher.setMinOrderAmount(request.minOrderAmount() != null ? request.minOrderAmount() : 0L);
        voucher.setUsageLimit(request.usageLimit());
        voucher.setStartsAt(request.startsAt());
        voucher.setEndsAt(request.endsAt());
        voucher.setActive(isActive);
    }

    private static VoucherScope resolveScope(VoucherScope scope) {
        return scope != null ? scope : VoucherScope.ORDER;
    }

    private static String normalizeCode(String rawCode) {
        String normalized = InputValidationSupport.normalizeOptionalText(rawCode);
        if (normalized == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Vui lòng nhập mã giảm giá");
        }
        return normalized.toUpperCase(Locale.ROOT);
    }
}
