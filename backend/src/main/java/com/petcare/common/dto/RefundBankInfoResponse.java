package com.petcare.common.dto;

import java.time.Instant;

/**
 * Customer refund destination bank account details stored on a payment transaction.
 */
public record RefundBankInfoResponse(
        String bankCode,
        String bankName,
        String accountNumber,
        String accountName,
        Instant submittedAt
) {
}
