package com.petcare.common.port;

import com.petcare.common.domain.MembershipSourceType;
import com.petcare.common.domain.MembershipTier;
import com.petcare.common.domain.PetSpecies;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.common.dto.PosCustomerLookupResponse;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Identity & Pet boundary port exposing customer, staff, address, pet, and membership capabilities
 * without leaking JPA entities across service boundaries.
 */
public interface IdentityPort {

    Optional<UserSnapshot> findUserById(Long userId);

    Map<Long, UserSnapshot> findUsersByIds(Collection<Long> userIds);

    boolean existsUserById(Long userId);

    List<UserSnapshot> findUsersByRoleAndStatus(UserRole role, UserStatus status);

    List<UserSnapshot> findUsersByRolesAndStatus(Collection<UserRole> roles, UserStatus status);

    Optional<AddressSnapshot> findAddressByIdAndUserId(Long addressId, Long userId);

    PetSnapshot requireOwnedActivePet(Long petId, Long ownerId);

    List<PetSnapshot> findActivePetsByOwnerId(Long ownerId);

    void recordMembershipSpend(
            Long userId,
            MembershipSourceType sourceType,
            Long sourceId,
            String sourceCode,
            long amount
    );

    UserSnapshot ensureGroomerAccount(String email, String fullName, String phone, String rawPassword);

    List<PosCustomerLookupResponse> searchCustomersForPos(String query);

    record UserSnapshot(
            Long id,
            String email,
            String fullName,
            String phone,
            UserRole role,
            UserStatus status,
            MembershipTier membershipTier,
            long totalSpent
    ) {
    }

    record AddressSnapshot(
            Long id,
            Long userId,
            String receiverName,
            String phone,
            String street,
            String ward,
            String district,
            String province,
            Double latitude,
            Double longitude
    ) {
    }

    record PetSnapshot(
            Long id,
            Long ownerId,
            String name,
            PetSpecies species,
            String breed,
            BigDecimal weightKg,
            List<String> allergenTags,
            String allergies
    ) {
    }
}
