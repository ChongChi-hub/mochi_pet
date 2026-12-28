package com.petcare.user.service;

import com.petcare.auth.service.SessionRevocationService;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.dto.AdminCreateUserRequest;
import com.petcare.user.dto.UpdateUserRoleRequest;
import com.petcare.user.dto.UpdateUserStatusRequest;
import com.petcare.user.dto.UserProfileResponse;
import com.petcare.user.repository.UserRepository;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service handling admin user provisioning, RBAC role updates, and account status management.
 */
@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final SessionRevocationService sessionRevocationService;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(
            UserRepository userRepository,
            SessionRevocationService sessionRevocationService,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.sessionRevocationService = sessionRevocationService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Page<UserProfileResponse> listUsers(UserRole role, UserStatus status, Pageable pageable) {
        return userRepository.findByFilters(role, status, pageable)
                .map(UserProfileResponse::from);
    }

    @Transactional
    public UserProfileResponse createUser(AdminCreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new AppException(ErrorCode.EMAIL_EXISTS, "Email đã được đăng ký");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(normalizeOptionalPhone(request.phone()));
        user.setRole(request.role());
        user.setStatus(UserStatus.ACTIVE);

        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(ErrorCode.EMAIL_EXISTS, "Email đã được đăng ký");
        }

        return UserProfileResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateUserRole(
            AuthPrincipal principal,
            Long targetUserId,
            UpdateUserRoleRequest request
    ) {
        if (principal != null && principal.userId().equals(targetUserId) && request.role() != UserRole.ADMIN) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Quản trị viên không thể tự gỡ bỏ quyền ADMIN của chính mình");
        }

        User user = findUserById(targetUserId);
        user.setRole(request.role());
        return UserProfileResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserProfileResponse updateUserStatus(
            AuthPrincipal principal,
            Long targetUserId,
            UpdateUserStatusRequest request
    ) {
        if (principal != null && principal.userId().equals(targetUserId) && request.status() == UserStatus.LOCKED) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Quản trị viên không thể tự khóa tài khoản của chính mình");
        }

        User user = findUserById(targetUserId);
        user.setStatus(request.status());
        user = userRepository.saveAndFlush(user);

        if (request.status() == UserStatus.LOCKED) {
            sessionRevocationService.revokeAllSessionsForUser(targetUserId);
        }

        return UserProfileResponse.from(user);
    }

    private User findUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy người dùng"));
    }

    private String normalizeOptionalPhone(String phone) {
        if (phone == null) {
            return null;
        }
        String trimmed = phone.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
