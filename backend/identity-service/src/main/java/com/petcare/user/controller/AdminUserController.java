package com.petcare.user.controller;

import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.dto.AdminCreateUserRequest;
import com.petcare.user.dto.UpdateUserRoleRequest;
import com.petcare.user.dto.UpdateUserStatusRequest;
import com.petcare.user.dto.UserProfileResponse;
import com.petcare.user.service.AdminUserService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin-only REST endpoints for user listing, staff creation, role assignment, and account locking.
 */
@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "email", "fullName", "role", "status", "createdAt"
    );

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserProfileResponse>>> listUsers(
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) UserStatus status,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Pageable sanitizedPageable = sanitizePageable(pageable);
        Page<UserProfileResponse> page = adminUserService.listUsers(role, status, sanitizedPageable);
        return ResponseEntity.ok(ApiResponse.ok(page.getContent(), ApiMeta.from(page)));
    }

    private Pageable sanitizePageable(Pageable pageable) {
        Sort requestedSort = pageable.getSort();
        for (Sort.Order order : requestedSort) {
            if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
                throw new AppException(
                        ErrorCode.VALIDATION_ERROR,
                        "Trường sắp xếp không được hỗ trợ: " + order.getProperty()
                );
            }
        }
        int safePage = Math.max(0, pageable.getPageNumber());
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, pageable.getPageSize()));
        Sort safeSort = requestedSort.isSorted() ? requestedSort : Sort.by(Sort.Direction.DESC, "id");
        return PageRequest.of(safePage, safeSize, safeSort);
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserProfileResponse>> createUser(
            @Valid @RequestBody AdminCreateUserRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(adminUserService.createUser(request)));
    }

    @PutMapping("/{id}/role")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateUserRole(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRoleRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminUserService.updateUserRole(principal, id, request)));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateUserStatus(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminUserService.updateUserStatus(principal, id, request)));
    }
}
