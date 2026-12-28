package com.petcare.user.service;

import com.petcare.common.domain.MembershipSourceType;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.common.dto.PosCustomerLookupResponse;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.port.IdentityPort;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.repository.PetRepository;
import com.petcare.user.domain.Address;
import com.petcare.user.domain.User;
import com.petcare.user.repository.AddressRepository;
import com.petcare.user.repository.UserRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Local in-process implementation of {@link IdentityPort} owned by the identity bounded context.
 */
@Service
public class IdentityPortImpl implements IdentityPort {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final PetRepository petRepository;
    private final MembershipService membershipService;
    private final PasswordEncoder passwordEncoder;
    private final String defaultPassword;

    public IdentityPortImpl(
            UserRepository userRepository,
            AddressRepository addressRepository,
            PetRepository petRepository,
            MembershipService membershipService,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.password:}") String defaultPassword
    ) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.petRepository = petRepository;
        this.membershipService = membershipService;
        this.passwordEncoder = passwordEncoder;
        this.defaultPassword = defaultPassword;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserSnapshot> findUserById(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return userRepository.findById(userId).map(IdentityPortImpl::toUserSnapshot);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, UserSnapshot> findUsersByIds(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, UserSnapshot> result = new HashMap<>();
        for (User user : userRepository.findAllById(userIds)) {
            result.put(user.getId(), toUserSnapshot(user));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsUserById(Long userId) {
        return userId != null && userRepository.existsById(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserSnapshot> findUsersByRoleAndStatus(UserRole role, UserStatus status) {
        return userRepository.findByRoleAndStatus(role, status).stream()
                .map(IdentityPortImpl::toUserSnapshot)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserSnapshot> findUsersByRolesAndStatus(Collection<UserRole> roles, UserStatus status) {
        return userRepository.findByRoleInAndStatus(roles, status).stream()
                .map(IdentityPortImpl::toUserSnapshot)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AddressSnapshot> findAddressByIdAndUserId(Long addressId, Long userId) {
        if (addressId == null || userId == null) {
            return Optional.empty();
        }
        return addressRepository.findByIdAndUserId(addressId, userId).map(IdentityPortImpl::toAddressSnapshot);
    }

    @Override
    @Transactional(readOnly = true)
    public PetSnapshot requireOwnedActivePet(Long petId, Long ownerId) {
        if (ownerId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục");
        }
        if (petId == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy thú cưng");
        }
        return petRepository.findByIdAndOwnerIdAndDeletedAtIsNull(petId, ownerId)
                .map(IdentityPortImpl::toPetSnapshot)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy thú cưng"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PetSnapshot> findActivePetsByOwnerId(Long ownerId) {
        if (ownerId == null) {
            return List.of();
        }
        return petRepository.findByOwnerIdAndDeletedAtIsNullOrderByCreatedAtDesc(ownerId).stream()
                .map(IdentityPortImpl::toPetSnapshot)
                .toList();
    }

    @Override
    @Transactional
    public void recordMembershipSpend(
            Long userId,
            MembershipSourceType sourceType,
            Long sourceId,
            String sourceCode,
            long amount
    ) {
        membershipService.recordSpend(userId, sourceType, sourceId, sourceCode, amount);
    }

    @Override
    @Transactional
    public UserSnapshot ensureGroomerAccount(String email, String fullName, String phone, String rawPassword) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseGet(() -> {
                    String effectivePassword = (rawPassword != null && !rawPassword.isBlank())
                            ? rawPassword
                            : defaultPassword;
                    if (effectivePassword == null || effectivePassword.isBlank()) {
                        throw new IllegalStateException(
                                "app.admin.password must be configured to seed demo groomer accounts"
                        );
                    }
                    User groomer = new User();
                    groomer.setEmail(normalizedEmail);
                    groomer.setPasswordHash(passwordEncoder.encode(effectivePassword));
                    groomer.setFullName(fullName);
                    groomer.setPhone(phone);
                    groomer.setRole(UserRole.GROOMER);
                    groomer.setStatus(UserStatus.ACTIVE);
                    return userRepository.save(groomer);
                });
        return toUserSnapshot(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PosCustomerLookupResponse> searchCustomersForPos(String query) {
        return membershipService.searchCustomersForPos(query);
    }

    private static UserSnapshot toUserSnapshot(User user) {
        return new UserSnapshot(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getRole(),
                user.getStatus(),
                user.getMembershipTier(),
                user.getTotalSpent()
        );
    }

    private static AddressSnapshot toAddressSnapshot(Address address) {
        return new AddressSnapshot(
                address.getId(),
                address.getUser().getId(),
                address.getReceiverName(),
                address.getPhone(),
                address.getStreet(),
                address.getWard(),
                address.getDistrict(),
                address.getProvince(),
                address.getLatitude(),
                address.getLongitude()
        );
    }

    private static PetSnapshot toPetSnapshot(Pet pet) {
        List<String> tags = pet.getAllergenTags() != null ? new ArrayList<>(pet.getAllergenTags()) : List.of();
        return new PetSnapshot(
                pet.getId(),
                pet.getOwner().getId(),
                pet.getName(),
                pet.getSpecies(),
                pet.getBreed(),
                pet.getWeightKg(),
                tags,
                pet.getAllergies()
        );
    }
}
