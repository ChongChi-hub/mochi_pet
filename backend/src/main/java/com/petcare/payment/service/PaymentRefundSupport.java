package com.petcare.payment.service;

import com.petcare.booking.domain.Booking;
import com.petcare.notification.domain.NotificationType;
import com.petcare.notification.event.AdminRefundRequestedEvent;
import com.petcare.order.domain.Order;
import com.petcare.payment.domain.Payment;
import com.petcare.payment.dto.RefundBankInfoRequest;
import java.text.NumberFormat;
import java.time.Instant;
import java.util.Locale;

/**
 * Shared normalization, persistence, and admin-notification helpers for manual refunds on {@link Payment}.
 */
public final class PaymentRefundSupport {

    private PaymentRefundSupport() {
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

    public static AdminRefundRequestedEvent buildOrderRefundAlert(Order order, boolean hasBankInfo) {
        String bankSuffix = hasBankInfo
                ? " Khách đã gửi tài khoản nhận hoàn tiền để quét VietQR."
                : " Đang chờ khách cung cấp tài khoản nhận hoàn tiền.";
        return new AdminRefundRequestedEvent(
                NotificationType.ORDER,
                "Yêu cầu hoàn tiền đơn hàng",
                "Đơn hàng " + order.getCode() + " đã hủy sau thanh toán, cần hoàn "
                        + formatVnd(order.getTotal()) + "." + bankSuffix,
                "/admin/orders?code=" + order.getCode()
        );
    }

    public static AdminRefundRequestedEvent buildBookingRefundAlert(
            Booking booking,
            long refundAmount,
            boolean hasBankInfo
    ) {
        String bankSuffix = hasBankInfo
                ? " Khách đã gửi tài khoản nhận hoàn tiền để quét VietQR."
                : " Đang chờ khách cung cấp tài khoản nhận hoàn tiền.";
        return new AdminRefundRequestedEvent(
                NotificationType.BOOKING,
                "Yêu cầu hoàn tiền cọc lịch Spa",
                "Lịch hẹn " + booking.getCode() + " đã hủy trước 24h, cần hoàn "
                        + formatVnd(refundAmount) + "." + bankSuffix,
                "/admin/bookings?code=" + booking.getCode()
        );
    }

    public static AdminRefundRequestedEvent buildRefundBankUpdatedAlert(
            Order order,
            Booking booking,
            Payment payment
    ) {
        String bankSummary = payment.getRefundBankName() + " - " + payment.getRefundAccountNumber();
        if (order != null) {
            return new AdminRefundRequestedEvent(
                    NotificationType.ORDER,
                    "Khách đã gửi STK hoàn tiền đơn hàng",
                    "Đơn hàng " + order.getCode() + " đã cập nhật tài khoản nhận hoàn tiền ("
                            + bankSummary + ", " + formatVnd(payment.getAmount()) + ").",
                    "/admin/orders?code=" + order.getCode()
            );
        }
        return new AdminRefundRequestedEvent(
                NotificationType.BOOKING,
                "Khách đã gửi STK hoàn tiền cọc Spa",
                "Lịch hẹn " + booking.getCode() + " đã cập nhật tài khoản nhận hoàn tiền ("
                        + bankSummary + ", " + formatVnd(payment.getAmount()) + ").",
                "/admin/bookings?code=" + booking.getCode()
        );
    }

    private static String formatVnd(long amount) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(amount) + " đ";
    }
}
