package com.petcare.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.petcare.common.exception.ErrorCode;
import java.util.List;

/**
 * Unified REST response envelope for all PetCare Hub endpoints.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        ApiMeta meta,
        ApiError error
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, null);
    }

    public static <T> ApiResponse<T> ok(T data, ApiMeta meta) {
        return new ApiResponse<>(true, data, meta, null);
    }

    public static ApiResponse<Void> error(ErrorCode code, String message) {
        return error(code, message, List.of());
    }

    public static ApiResponse<Void> error(ErrorCode code, String message, List<String> details) {
        return new ApiResponse<>(false, null, null, new ApiError(code.getCode(), message, details));
    }
}
