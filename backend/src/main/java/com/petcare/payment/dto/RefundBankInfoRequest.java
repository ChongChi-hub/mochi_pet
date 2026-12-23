package com.petcare.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Customer-submitted Vietnamese bank account details used by admin to issue a VietQR manual refund.
 */
public record RefundBankInfoRequest(
        @NotBlank(message = "Mã ngân hàng hoàn tiền không được để trống")
        @Pattern(regexp = "^[0-9A-Za-z_-]{2,32}$", message = "Mã ngân hàng hoàn tiền không hợp lệ")
        String bankCode,

        @NotBlank(message = "Tên ngân hàng hoàn tiền không được để trống")
        @Size(max = 120, message = "Tên ngân hàng hoàn tiền không được vượt quá 120 ký tự")
        String bankName,

        @NotBlank(message = "Số tài khoản hoàn tiền không được để trống")
        @Pattern(regexp = "^[0-9A-Za-z]{4,32}$", message = "Số tài khoản hoàn tiền phải từ 4 đến 32 ký tự chữ hoặc số")
        String accountNumber,

        @NotBlank(message = "Tên chủ tài khoản hoàn tiền không được để trống")
        @Size(max = 120, message = "Tên chủ tài khoản hoàn tiền không được vượt quá 120 ký tự")
        String accountName
) {
}
