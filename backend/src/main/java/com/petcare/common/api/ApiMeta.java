package com.petcare.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.data.domain.Page;

/**
 * Pagination metadata included in paginated API responses.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiMeta(
        Integer page,
        Integer size,
        Long total
) {
    public static ApiMeta from(Page<?> pageData) {
        return new ApiMeta(pageData.getNumber(), pageData.getSize(), pageData.getTotalElements());
    }
}
