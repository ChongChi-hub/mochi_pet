package com.petcare.pet.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.repository.PetRepository;
import com.petcare.user.domain.UserRole;
import org.springframework.stereotype.Component;

/**
 * Centralizes ownership and role-based access rules for active pet profiles.
 */
@Component
public class PetAccessPolicy {

    private final PetRepository petRepository;

    public PetAccessPolicy(PetRepository petRepository) {
        this.petRepository = petRepository;
    }

    /**
     * Resolves an active pet owned by the authenticated principal, returning 404 for cross-owner or soft-deleted pets.
     */
    public Pet requireOwnedPet(Long petId, AuthPrincipal principal) {
        requirePrincipal(principal);
        return petRepository.findByIdAndOwnerIdAndDeletedAtIsNull(petId, principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Pet not found"));
    }

    /**
     * Resolves an active pet readable by the authenticated principal according to role permissions.
     */
    public Pet requireReadablePet(Long petId, AuthPrincipal principal) {
        requirePrincipal(principal);
        if (principal.role() == UserRole.ADMIN) {
            return petRepository.findByIdAndDeletedAtIsNull(petId)
                    .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Pet not found"));
        }
        if (principal.role() == UserRole.CUSTOMER) {
            return requireOwnedPet(petId, principal);
        }
        // SALES and GROOMER cannot access pets until Sprint 4-5 introduces order/booking linkage.
        throw new AppException(ErrorCode.FORBIDDEN, "Access denied");
    }

    void requirePrincipal(AuthPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }
    }
}
