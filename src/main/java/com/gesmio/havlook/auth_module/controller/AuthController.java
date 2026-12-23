package com.gesmio.havlook.auth_module.controller;

import com.gesmio.havlook.auth_module.dto.*;
import com.gesmio.havlook.auth_module.exceptions.AuthException;
import com.gesmio.havlook.auth_module.exceptions.InvalidAuthRequestException;
import com.gesmio.havlook.auth_module.service.AuthService;
import com.gesmio.havlook.common.dto.CommonResponseDto;
import com.gesmio.havlook.device_detection.dto.DeviceInfo;
import com.gesmio.havlook.device_detection.service.DeviceInfoService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final DeviceInfoService deviceInfoService;

    // ============================================================
    // CUSTOMER REGISTRATION
    // ============================================================

    @PostMapping("/register")
    public ResponseEntity<CommonResponseDto<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request) {

        RegisterResponse response = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new CommonResponseDto<>(
                        true,
                        "Registration initiated successfully",
                        response
                ));
    }

    // ============================================================
    // COMPLETE CUSTOMER REGISTRATION
    // ============================================================

    @PostMapping("/register/complete")
    public ResponseEntity<CommonResponseDto<RegisterResponse>>
    completeRegistration(
            @Valid @RequestBody CompleteRegistrationRequest request) {

        RegisterResponse response =
                authService.completeRegistration(
                        request.getEmail(),
                        request.getPhone()
                );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Registration completed successfully",
                        response
                )
        );
    }

    // ============================================================
    // SELLER REGISTRATION
    // ============================================================

    @PostMapping("/register/seller")
    public ResponseEntity<CommonResponseDto<RegisterResponse>>
    registerSeller(
            @Valid @RequestBody SellerRegisterRequest request) {

        RegisterResponse response =
                authService.registerSeller(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new CommonResponseDto<>(
                        true,
                        "Seller registration initiated successfully",
                        response
                ));
    }

    // ============================================================
    // SELLER EMAIL OTP - VERIFY
    // ============================================================

    @PostMapping("/verify-seller-email-otp")
    public ResponseEntity<CommonResponseDto<Void>>
    verifySellerEmailOtp(
            @Valid @RequestBody VerifyEmailOtpRequest request) {

        authService.verifySellerEmailOtp(request);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Seller email OTP verified successfully",
                        null
                )
        );
    }

    // ============================================================
    // SELLER PHONE OTP - MSG91 WIDGET
    // ============================================================

    @PostMapping("/verify-seller-phone-otp")
    public ResponseEntity<CommonResponseDto<Void>>
    verifySellerPhoneOtp(
            @Valid @RequestBody VerifyPhoneWidgetRequest request) {

        authService.verifySellerPhoneOtpWidget(
                request.getPhone(),
                request.getAccessToken()
        );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Seller phone OTP verified successfully",
                        null
                )
        );
    }

    // ============================================================
    // LOGIN - COMMON / LEGACY
    // ============================================================

    @PostMapping("/login")
    public ResponseEntity<CommonResponseDto<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        DeviceInfo deviceInfo = resolveLoginDeviceInfo(request, httpRequest);

        LoginResponse response =
                authService.login(request, deviceInfo);

        response.setDeviceInfo(deviceInfo);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Login successful",
                        response
                )
        );
    }

    // ============================================================
    // CUSTOMER LOGIN
    // ============================================================

    @PostMapping("/customer/login")
    public ResponseEntity<CommonResponseDto<LoginResponse>>
    customerLogin(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        DeviceInfo deviceInfo = resolveLoginDeviceInfo(request, httpRequest);

        LoginResponse response =
                authService.customerLogin(request, deviceInfo);

        response.setDeviceInfo(deviceInfo);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Customer login successful",
                        response
                )
        );
    }

    // ============================================================
    // ADMIN LOGIN
    // ============================================================

    @PostMapping("/admin/login")
    public ResponseEntity<CommonResponseDto<LoginResponse>>
    adminLogin(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        DeviceInfo deviceInfo = resolveLoginDeviceInfo(request, httpRequest);

        LoginResponse response =
                authService.adminLogin(request, deviceInfo);

        response.setDeviceInfo(deviceInfo);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Admin login successful",
                        response
                )
        );
    }

    /**
     * Combines server-side User-Agent detection with optional client metadata.
     * Client metadata is descriptive only and is never treated as authentication proof.
     */
    private DeviceInfo resolveLoginDeviceInfo(
            LoginRequest loginRequest,
            HttpServletRequest httpRequest) {

        DeviceInfo detected = deviceInfoService.detectDevice(httpRequest);
        if (detected == null) {
            detected = new DeviceInfo();
        }

        LoginDeviceMetadata client = loginRequest.getDevice();
        if (client != null) {
            if (client.getPlatform() != null && !client.getPlatform().isBlank()) {
                detected.setPlatform(client.getPlatform().trim().toUpperCase(java.util.Locale.ROOT));
            }
            if (client.getDeviceIdentifier() != null && !client.getDeviceIdentifier().isBlank()) {
                detected.setDeviceIdentifier(client.getDeviceIdentifier().trim());
            }
            if (client.getDeviceModel() != null && !client.getDeviceModel().isBlank()) {
                detected.setDeviceModel(client.getDeviceModel().trim());
            }
            if (client.getAppVersion() != null && !client.getAppVersion().isBlank()) {
                detected.setAppVersion(client.getAppVersion().trim());
            }
        }

        return detected;
    }

    // ============================================================
    // REFRESH TOKEN
    // ============================================================

    @PostMapping("/refresh")
    public ResponseEntity<CommonResponseDto<TokenRefreshResponse>>
    refreshAccessToken(
            @Valid @RequestBody RefreshTokenRequest request) {

        try {
            TokenRefreshResponse response =
                    authService.refreshAccessToken(request);

            return ResponseEntity.ok(
                    new CommonResponseDto<>(
                            true,
                            "Token refreshed successfully",
                            response
                    )
            );

        } catch (AuthException ex) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(new CommonResponseDto<>(
                            false,
                            "Refresh token is expired or invalid. Please login again.",
                            null,
                            "TOKEN_ERROR"
                    ));
        }
    }

    // ============================================================
    // LOGOUT - CURRENT SESSION
    // ============================================================

    @PostMapping("/logout")
    public ResponseEntity<CommonResponseDto<Void>> logout(
            Authentication authentication,
            HttpServletRequest httpRequest) {

        Long userId = getAuthenticatedUserId(authentication);

        // SESSION_ID must be populated by JwtAuthenticationFilter
        // from the verified JWT sid claim.
        Object sessionIdAttribute =
                httpRequest.getAttribute("SESSION_ID");

        if (!(sessionIdAttribute instanceof String sessionId)
                || sessionId.isBlank()) {
            throw new InvalidAuthRequestException(
                    "Authenticated session is required"
            );
        }

        authService.logoutSession(userId, sessionId);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Current session logout successful",
                        null
                )
        );
    }

    // ============================================================
    // LOGOUT - ALL SESSIONS
    // ============================================================

    @PostMapping("/logout-all")
    public ResponseEntity<CommonResponseDto<Void>> logoutAll(
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        authService.logout(userId);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "All sessions logged out successfully",
                        null
                )
        );
    }

    private Long getAuthenticatedUserId(Authentication authentication) {

        if (authentication == null ||
                authentication.getName() == null ||
                authentication.getName().isBlank()) {

            throw new InvalidAuthRequestException(
                    "Authenticated user is required"
            );
        }

        try {
            return Long.valueOf(authentication.getName());

        } catch (NumberFormatException ex) {
            throw new AuthException(
                    "Invalid authenticated user",
                    ex
            );
        }
    }

    // ============================================================
    // EMAIL OTP - SEND
    // ============================================================

    @PostMapping("/email/send-otp")
    public ResponseEntity<CommonResponseDto<Void>>
    sendEmailOtp(
            @Valid @RequestBody SendEmailOtpRequest request) {

        authService.sendEmailOtp(request);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Email OTP sent successfully",
                        null
                )
        );
    }

    // ============================================================
    // EMAIL OTP - VERIFY
    // ============================================================

    @PostMapping("/email/verify-otp")
    public ResponseEntity<CommonResponseDto<Void>>
    verifyEmailOtp(
            @Valid @RequestBody VerifyEmailOtpRequest request) {

        authService.verifyEmailOtp(request);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Email OTP verified successfully",
                        null
                )
        );
    }

    // ============================================================
    // PHONE OTP - MSG91 WIDGET
    // ============================================================

    @PostMapping("/phone/verify-widget")
    public ResponseEntity<CommonResponseDto<Void>>
    verifyPhoneOtpWidget(
            @Valid @RequestBody VerifyPhoneWidgetRequest request) {

        authService.verifyPhoneOtpWidget(
                request.getPhone(),
                request.getAccessToken()
        );

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Phone OTP verified successfully",
                        null
                )
        );
    }

    // ============================================================
    // FORGOT PASSWORD
    // ============================================================

    @PostMapping("/forgot-password")
    public ResponseEntity<CommonResponseDto<Void>>
    forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        authService.forgotPassword(request);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "If the account exists, a password reset OTP has been sent",
                        null
                )
        );
    }

    // ============================================================
    // VERIFY RESET OTP
    // ============================================================

    @PostMapping("/forgot-password/verify-otp")
    public ResponseEntity<CommonResponseDto<Map<String, String>>>
    verifyResetOtp(
            @Valid @RequestBody VerifyResetOtpRequest request) {

        String resetToken = authService.verifyResetOtp(request);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "OTP verified successfully",
                        Map.of("resetToken", resetToken)
                )
        );
    }

    // ============================================================
    // RESET PASSWORD
    // ============================================================

    @PostMapping("/reset-password")
    public ResponseEntity<CommonResponseDto<Void>>
    resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        authService.resetPassword(request);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Password reset successfully",
                        null
                )
        );
    }

    // ============================================================
    // SELLER FORGOT PASSWORD
    // ============================================================

    @PostMapping("/seller/forgot-password")
    public ResponseEntity<CommonResponseDto<Void>>
    forgotSellerPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        authService.forgotSellerPassword(request);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "If the seller account exists, a password reset OTP has been sent",
                        null
                )
        );
    }

    // ============================================================
    // SELLER VERIFY RESET OTP
    // ============================================================

    @PostMapping("/seller/forgot-password/verify-otp")
    public ResponseEntity<CommonResponseDto<Map<String, String>>>
    verifySellerResetOtp(
            @Valid @RequestBody VerifyResetOtpRequest request) {

        String resetToken =
                authService.verifySellerResetOtp(request);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Seller OTP verified successfully",
                        Map.of("resetToken", resetToken)
                )
        );
    }

    // ============================================================
    // SELLER RESET PASSWORD
    // ============================================================

    @PostMapping("/seller/reset-password")
    public ResponseEntity<CommonResponseDto<Void>>
    resetSellerPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        authService.resetSellerPassword(request);

        return ResponseEntity.ok(
                new CommonResponseDto<>(
                        true,
                        "Seller password reset successfully",
                        null
                )
        );
    }
}