package com.petcare.order.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Shipper GPS location update payload for an active SHIPPING order.
 */
public record ShipperLocationRequest(
        @NotNull(message = "Vui lòng nhập vĩ độ")
        @DecimalMin(value = "-90.0", message = "Vĩ độ phải nằm trong khoảng -90 đến 90")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải nằm trong khoảng -90 đến 90")
        Double latitude,

        @NotNull(message = "Vui lòng nhập kinh độ")
        @DecimalMin(value = "-180.0", message = "Kinh độ phải nằm trong khoảng -180 đến 180")
        @DecimalMax(value = "180.0", message = "Kinh độ phải nằm trong khoảng -180 đến 180")
        Double longitude,

        @Size(max = 255, message = "Tên đường không được vượt quá 255 ký tự")
        String currentRoad
) {
    public ShipperLocationRequest(Double latitude, Double longitude) {
        this(latitude, longitude, null);
    }
}
