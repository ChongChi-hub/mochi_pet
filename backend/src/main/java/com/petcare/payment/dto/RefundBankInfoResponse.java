package com.petcare.payment.dto;

import com.petcare.payment.domain.Payment;
import java.time.Instant;

/**
 * Customer refund destination bank account details stored on a {@link Payment}.
 */
public record RefundBankInfoResponse(
        String bankCode,
        String bankName,
        String accountNumber,
        String accountName,
        Instant submittedAt
) {
    public static RefundBankInfoResponse from(Payment payment) {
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
}
