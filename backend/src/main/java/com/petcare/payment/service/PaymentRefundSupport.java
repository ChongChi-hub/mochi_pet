package com.petcare.payment.service;

import com.petcare.common.domain.NotificationType;
import com.petcare.common.dto.RefundBankInfoRequest;
import com.petcare.common.dto.RefundBankInfoResponse;
import com.petcare.common.event.AdminRefundRequestedEvent;
import com.petcare.payment.domain.Payment;
import java.text.NumberFormat;
import java.time.Instant;
import java.util.Locale;

/**
 * Shared normalization, snapshot conversion, and admin-notification helpers for manual refunds on {@link Payment}.
 */
public final class PaymentRefundSupport {

    private PaymentRefundSupport() {
    }

    public static RefundBankInfoResponse toRefundBankInfo(Payment payment) {
        if (payment == null || payment.getRefundAccountNumber() == null) {
            return null;
        }
        return new RefundBankInfoResponse(
                payment.getRefundBankCode(),
                payment.getRefundBankName(),
                payment.getRefundAccountNumber(),
                payment.getRefundAccountName(),
                payment.getRefundSubmittedAt()
        );
    }

    public static void applyRefundBankInfo(Payment payment, RefundBankInfoRequest request, Instant submittedAt) {
        if (payment == null || request == null) {
            return;
        }
        payment.applyRefundBankInfo(
                request.bankCode().trim().toUpperCase(Locale.ROOT),
                request.bankName().trim(),
                request.accountNumber().trim(),
                request.accountName().trim().toUpperCase(Locale.ROOT),
                submittedAt
        );
    }

    public static AdminRefundRequestedEvent buildRefundBankUpdatedAlert(
            String orderCode,
            String bookingCode,
            Payment payment
    ) {
        String bankSummary = payment.getRefundBankName() + " - " + payment.getRefundAccountNumber();
        if (orderCode != null) {
            return new AdminRefundRequestedEvent(
                    NotificationType.ORDER,
                    "Khách đã gửi STK hoàn tiền đơn hàng",
                    "Đơn hàng " + orderCode + " đã cập nhật tài khoản nhận hoàn tiền ("
                            + bankSummary + ", " + formatVnd(payment.getAmount()) + ").",
                    "/admin/orders?code=" + orderCode
            );
        }
        return new AdminRefundRequestedEvent(
                NotificationType.BOOKING,
                "Khách đã gửi STK hoàn tiền cọc Spa",
                "Lịch hẹn " + bookingCode + " đã cập nhật tài khoản nhận hoàn tiền ("
                        + bankSummary + ", " + formatVnd(payment.getAmount()) + ").",
                "/admin/bookings?code=" + bookingCode
        );
    }

    private static String formatVnd(long amount) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(amount) + " đ";
    }
}
