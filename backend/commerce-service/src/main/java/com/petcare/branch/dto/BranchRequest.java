package com.petcare.branch.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for creating or updating a store branch.
 */
public record BranchRequest(
        @NotBlank(message = "Vui lòng nhập tên chi nhánh")
        @Size(max = 150, message = "Tên chi nhánh không được vượt quá 150 ký tự")
        String name,

        @JsonProperty("isHeadquarters")
        Boolean isHeadquarters,

        @NotBlank(message = "Vui lòng nhập địa chỉ chi nhánh")
        @Size(max = 400, message = "Địa chỉ chi nhánh không được vượt quá 400 ký tự")
        String address,

        @NotBlank(message = "Vui lòng nhập số điện thoại chi nhánh")
        @Size(max = 30, message = "Số điện thoại chi nhánh không được vượt quá 30 ký tự")
        String phone,

        @NotNull(message = "Vui lòng nhập vĩ độ")
        @DecimalMin(value = "-90.0", message = "Vĩ độ phải nằm trong khoảng -90 đến 90")
        @DecimalMax(value = "90.0", message = "Vĩ độ phải nằm trong khoảng -90 đến 90")
        Double latitude,

        @NotNull(message = "Vui lòng nhập kinh độ")
        @DecimalMin(value = "-180.0", message = "Kinh độ phải nằm trong khoảng -180 đến 180")
        @DecimalMax(value = "180.0", message = "Kinh độ phải nằm trong khoảng -180 đến 180")
        Double longitude,

        @JsonProperty("isActive")
        Boolean isActive
) {
}
