package com.petcare.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload for creating or updating a customer's address book entry.
 */
public record AddressRequest(
        @NotBlank(message = "Vui lòng nhập tên người nhận")
        @Size(max = 150, message = "Tên người nhận không được vượt quá 150 ký tự")
        String receiverName,

        @NotBlank(message = "Vui lòng nhập số điện thoại")
        @Size(max = 30, message = "Số điện thoại không được vượt quá 30 ký tự")
        String phone,

        @NotBlank(message = "Vui lòng nhập tỉnh/thành phố")
        @Size(max = 100, message = "Tỉnh/thành phố không được vượt quá 100 ký tự")
        String province,

        @NotBlank(message = "Vui lòng nhập quận/huyện")
        @Size(max = 100, message = "Quận/huyện không được vượt quá 100 ký tự")
        String district,

        @NotBlank(message = "Vui lòng nhập phường/xã")
        @Size(max = 100, message = "Phường/xã không được vượt quá 100 ký tự")
        String ward,

        @NotBlank(message = "Vui lòng nhập địa chỉ chi tiết")
        @Size(max = 255, message = "Địa chỉ chi tiết không được vượt quá 255 ký tự")
        String street,

        @JsonProperty("isDefault")
        Boolean isDefault,

        @DecimalMin(value = "-90.0", message = "Vĩ độ phải nằm trong khoảng -90 đến 90")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải nằm trong khoảng -90 đến 90")
        Double latitude,

        @DecimalMin(value = "-180.0", message = "Kinh độ phải nằm trong khoảng -180 đến 180")
        @DecimalMax(value = "180.0", message = "Kinh độ phải nằm trong khoảng -180 đến 180")
        Double longitude
) {
    public AddressRequest(
            String receiverName,
            String phone,
            String province,
            String district,
            String ward,
            String street,
            Boolean isDefault
    ) {
        this(receiverName, phone, province, district, ward, street, isDefault, null, null);
    }
}
