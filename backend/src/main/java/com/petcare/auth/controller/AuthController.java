package com.petcare.auth.controller;

import com.petcare.auth.dto.AuthResponse;
import com.petcare.auth.dto.ChangePasswordRequest;
import com.petcare.auth.dto.ForgotPasswordRequest;
import com.petcare.auth.dto.LoginRequest;
import com.petcare.auth.dto.LogoutRequest;
import com.petcare.auth.dto.RefreshRequest;
import com.petcare.auth.dto.RegisterOtpResponse;
import com.petcare.auth.dto.RegisterRequest;
import com.petcare.auth.dto.ResendRegistrationOtpRequest;
import com.petcare.auth.dto.ResetPasswordRequest;
import com.petcare.auth.dto.VerifyRegistrationOtpRequest;
import com.petcare.auth.service.AuthService;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for authentication, token refresh rotation, and password management.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterOtpResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(authService.register(request)));
    }

    @PostMapping("/register/verify-otp")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyRegistrationOtp(
            @Valid @RequestBody VerifyRegistrationOtpRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(authService.verifyRegistrationOtp(request)));
    }

    @PostMapping("/register/resend-otp")
    public ResponseEntity<ApiResponse<RegisterOtpResponse>> resendRegistrationOtp(
            @Valid @RequestBody ResendRegistrationOtpRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(authService.resendRegistrationOtp(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok(authService.login(request, httpRequest.getRemoteAddr())));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(authService.refresh(request)));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody LogoutRequest request
    ) {
        authService.logout(principal, request);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(principal, request);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
