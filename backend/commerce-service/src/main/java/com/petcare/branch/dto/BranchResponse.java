package com.petcare.branch.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.petcare.branch.domain.StoreBranch;
import java.time.Instant;

/**
 * Store branch API representation.
 */
public record BranchResponse(
        Long id,
        String name,
        @JsonProperty("isHeadquarters") boolean isHeadquarters,
        String address,
        String phone,
        Double latitude,
        Double longitude,
        @JsonProperty("isActive") boolean isActive,
        Instant createdAt,
        Instant updatedAt
) {
    public static BranchResponse from(StoreBranch branch) {
        return new BranchResponse(
                branch.getId(),
                branch.getName(),
                branch.isHeadquarters(),
                branch.getAddress(),
                branch.getPhone(),
                branch.getLatitude(),
                branch.getLongitude(),
                branch.isActive(),
                branch.getCreatedAt(),
                branch.getUpdatedAt()
        );
    }
}
