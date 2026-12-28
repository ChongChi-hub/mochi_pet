package com.petcare.user.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.user.domain.Address;
import com.petcare.user.domain.User;
import com.petcare.user.dto.AddressRequest;
import com.petcare.user.dto.AddressResponse;
import com.petcare.user.dto.UpdateAvatarRequest;
import com.petcare.user.dto.UpdateProfileRequest;
import com.petcare.user.dto.UserProfileResponse;
import com.petcare.user.repository.AddressRepository;
import com.petcare.user.repository.UserRepository;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service handling authenticated user profile updates and customer address book operations.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;

    public UserService(UserRepository userRepository, AddressRepository addressRepository) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(AuthPrincipal principal) {
        return UserProfileResponse.from(findAuthenticatedUser(principal));
    }

    @Transactional
    public UserProfileResponse updateProfile(AuthPrincipal principal, UpdateProfileRequest request) {
        User user = findAuthenticatedUser(principal);
        user.setFullName(request.fullName().trim());
        user.setPhone(normalizeOptionalPhone(request.phone()));
        return UserProfileResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserProfileResponse updateAvatar(AuthPrincipal principal, UpdateAvatarRequest request) {
        String validatedUrl = validateHttpUrl(request.avatarUrl());
        User user = findAuthenticatedUser(principal);
        user.setAvatarUrl(validatedUrl);
        return UserProfileResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> listAddresses(AuthPrincipal principal) {
        findAuthenticatedUser(principal);
        return addressRepository.findByUserIdOrderByIsDefaultDescIdDesc(principal.userId())
                .stream()
                .map(AddressResponse::from)
                .toList();
    }

    @Transactional
    public AddressResponse createAddress(AuthPrincipal principal, AddressRequest request) {
        User user = findAuthenticatedUserForUpdate(principal);
        boolean makeDefault = Boolean.TRUE.equals(request.isDefault());
        if (makeDefault) {
            addressRepository.clearDefaultByUserId(user.getId());
            // clearDefaultByUserId uses clearAutomatically=true, so acquire a managed reference in the fresh context.
            user = userRepository.getReferenceById(user.getId());
        }

        Address address = new Address();
        address.setUser(user);
        applyAddressFields(address, request, makeDefault);

        return AddressResponse.from(addressRepository.save(address));
    }

    @Transactional
    public AddressResponse updateAddress(AuthPrincipal principal, Long addressId, AddressRequest request) {
        User user = findAuthenticatedUserForUpdate(principal);
        Address address = findOwnedAddress(user.getId(), addressId);
        boolean makeDefault = Boolean.TRUE.equals(request.isDefault());
        if (makeDefault) {
            addressRepository.clearDefaultByUserId(user.getId());
            // clearDefaultByUserId uses clearAutomatically=true, so re-fetch the managed entity.
            address = findOwnedAddress(user.getId(), addressId);
        }

        applyAddressFields(address, request, makeDefault);
        return AddressResponse.from(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(AuthPrincipal principal, Long addressId) {
        User user = findAuthenticatedUser(principal);
        Address address = findOwnedAddress(user.getId(), addressId);
        addressRepository.delete(address);
    }

    private User findAuthenticatedUser(AuthPrincipal principal) {
        requirePrincipal(principal);
        return userRepository.findById(principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập"));
    }

    private User findAuthenticatedUserForUpdate(AuthPrincipal principal) {
        requirePrincipal(principal);
        return userRepository.findByIdForUpdate(principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập"));
    }

    private void requirePrincipal(AuthPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập");
        }
    }

    private Address findOwnedAddress(Long userId, Long addressId) {
        return addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy địa chỉ"));
    }

    private void applyAddressFields(Address address, AddressRequest request, boolean makeDefault) {
        address.setReceiverName(request.receiverName().trim());
        address.setPhone(request.phone().trim());
        address.setProvince(request.province().trim());
        address.setDistrict(request.district().trim());
        address.setWard(request.ward().trim());
        address.setStreet(request.street().trim());
        address.setDefault(makeDefault);
        address.setLatitude(InputValidationSupport.validateOptionalLatitude(request.latitude()));
        address.setLongitude(InputValidationSupport.validateOptionalLongitude(request.longitude()));
    }

    private String validateHttpUrl(String rawUrl) {
        String trimmed = rawUrl.trim();
        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Đường dẫn ảnh đại diện phải là đường dẫn HTTP hoặc HTTPS hợp lệ");
        }

        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
        if ((!"http".equals(scheme) && !"https".equals(scheme))
                || uri.getHost() == null
                || uri.getHost().isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Đường dẫn ảnh đại diện phải là đường dẫn HTTP hoặc HTTPS hợp lệ");
        }
        return trimmed;
    }

    private String normalizeOptionalPhone(String phone) {
        if (phone == null) {
            return null;
        }
        String trimmed = phone.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
