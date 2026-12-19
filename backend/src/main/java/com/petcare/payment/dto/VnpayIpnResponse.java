package com.petcare.payment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Root JSON acknowledgement required by the VNPay IPN specification.
 */
public record VnpayIpnResponse(
        @JsonProperty("RspCode")
        String rspCode,
        @JsonProperty("Message")
        String message
) {
}
