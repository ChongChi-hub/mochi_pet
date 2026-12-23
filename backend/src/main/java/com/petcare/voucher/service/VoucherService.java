package com.petcare.voucher.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.voucher.domain.Voucher;
import com.petcare.voucher.domain.VoucherDiscountType;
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
 * Business logic for voucher administration, customer preview, and atomic checkout claim/release.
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

        long discountAmount = validateAndCalculateDiscount(voucher, request.subtotal(), Instant.now());
        int remaining = Math.max(0, voucher.getUsageLimit() - voucher.getUsedCount());
        return new VoucherPreviewResponse(
                voucher.getCode(),
                voucher.getName(),
                voucher.getDiscountType(),
                discountAmount,
                remaining
        );
    }

    /**
     * Atomically locks the voucher row, validates eligibility, increments {@code usedCount},
     * and calculates the VND discount for checkout.
     */
    @Transactional
    public VoucherClaimResult claimVoucherForOrder(String rawCode, long subtotal, Instant now) {
        String normalizedCode = normalizeCode(rawCode);
        Voucher voucher = voucherRepository.findByCodeIgnoreCaseForUpdate(normalizedCode)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phiếu giảm giá"));

        long discountAmount = validateAndCalculateDiscount(voucher, subtotal, now);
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

    private long validateAndCalculateDiscount(Voucher voucher, long subtotal, Instant now) {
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

        long rawDiscount;
        if (voucher.getDiscountType() == VoucherDiscountType.PERCENT) {
            rawDiscount = BigDecimal.valueOf(subtotal)
                    .multiply(BigDecimal.valueOf(voucher.getDiscountValue()))
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR)
                    .longValue();
            if (voucher.getMaxDiscountAmount() != null) {
                rawDiscount = Math.min(rawDiscount, voucher.getMaxDiscountAmount());
            }
        } else {
            rawDiscount = voucher.getDiscountValue();
        }
        return Math.max(0L, Math.min(subtotal, rawDiscount));
    }

    private void validateVoucherConfiguration(AdminVoucherRequest request) {
        if (request.discountType() == VoucherDiscountType.PERCENT && request.discountValue() > 100L) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Phần trăm giảm giá không được vượt quá 100%"
            );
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
        voucher.setCode(normalizedCode);
        voucher.setName(request.name().trim());
        voucher.setDescription(InputValidationSupport.normalizeOptionalText(request.description()));
        voucher.setDiscountType(request.discountType());
        voucher.setDiscountValue(request.discountValue());
        voucher.setMaxDiscountAmount(
                request.discountType() == VoucherDiscountType.PERCENT ? request.maxDiscountAmount() : null
        );
        voucher.setMinOrderAmount(request.minOrderAmount() != null ? request.minOrderAmount() : 0L);
        voucher.setUsageLimit(request.usageLimit());
        voucher.setStartsAt(request.startsAt());
        voucher.setEndsAt(request.endsAt());
        voucher.setActive(isActive);
    }

    private static String normalizeCode(String rawCode) {
        String normalized = InputValidationSupport.normalizeOptionalText(rawCode);
        if (normalized == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Vui lòng nhập mã giảm giá");
        }
        return normalized.toUpperCase(Locale.ROOT);
    }
}
