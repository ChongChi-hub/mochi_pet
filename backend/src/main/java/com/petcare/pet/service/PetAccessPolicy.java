package com.petcare.pet.service;

import com.petcare.common.domain.UserRole;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.port.BookingLifecyclePort;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.repository.PetRepository;
import org.springframework.stereotype.Component;

/**
 * Centralizes ownership and role-based access rules for active pet profiles.
 */
@Component
public class PetAccessPolicy {

    private final PetRepository petRepository;
    private final BookingLifecyclePort bookingLifecyclePort;

    public PetAccessPolicy(PetRepository petRepository, BookingLifecyclePort bookingLifecyclePort) {
        this.petRepository = petRepository;
        this.bookingLifecyclePort = bookingLifecyclePort;
    }

    /**
     * Resolves an active pet owned by the authenticated principal, returning 404 for cross-owner or soft-deleted pets.
     */
    public Pet requireOwnedPet(Long petId, AuthPrincipal principal) {
        requirePrincipal(principal);
        return petRepository.findByIdAndOwnerIdAndDeletedAtIsNull(petId, principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy thú cưng"));
    }

    /**
     * Resolves an active pet readable by the authenticated principal according to role permissions.
     */
    public Pet requireReadablePet(Long petId, AuthPrincipal principal) {
        requirePrincipal(principal);
        if (principal.role() == UserRole.ADMIN) {
            return findActivePetOrThrow(petId);
        }
        if (principal.role() == UserRole.CUSTOMER) {
            return requireOwnedPet(petId, principal);
        }
        if (principal.role() == UserRole.GROOMER) {
            if (!bookingLifecyclePort.existsBookingForPetAndGroomer(petId, principal.userId())) {
                throw new AppException(ErrorCode.FORBIDDEN, "Bạn không có quyền truy cập");
            }
            return findActivePetOrThrow(petId);
        }
        if (principal.role() == UserRole.SALES) {
            if (!bookingLifecyclePort.existsBookingForPet(petId)) {
                throw new AppException(ErrorCode.FORBIDDEN, "Bạn không có quyền truy cập");
            }
            return findActivePetOrThrow(petId);
        }
        throw new AppException(ErrorCode.FORBIDDEN, "Bạn không có quyền truy cập");
    }

    private Pet findActivePetOrThrow(Long petId) {
        return petRepository.findByIdAndDeletedAtIsNull(petId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy thú cưng"));
    }

    void requirePrincipal(AuthPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục");
        }
    }
}
