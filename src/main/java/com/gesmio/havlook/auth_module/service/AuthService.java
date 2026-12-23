
package com.gesmio.havlook.auth_module.service;

import com.gesmio.havlook.auth_module.dto.ForgotPasswordRequest;
import com.gesmio.havlook.auth_module.dto.LoginRequest;
import com.gesmio.havlook.auth_module.dto.LoginResponse;
import com.gesmio.havlook.auth_module.dto.RefreshTokenRequest;
import com.gesmio.havlook.auth_module.dto.RegisterRequest;
import com.gesmio.havlook.auth_module.dto.RegisterResponse;
import com.gesmio.havlook.auth_module.dto.ResetPasswordRequest;
import com.gesmio.havlook.auth_module.dto.SellerRegisterRequest;
import com.gesmio.havlook.auth_module.dto.SendEmailOtpRequest;
import com.gesmio.havlook.auth_module.dto.TokenRefreshResponse;
import com.gesmio.havlook.auth_module.dto.VerifyEmailOtpRequest;
import com.gesmio.havlook.auth_module.dto.VerifyResetOtpRequest;
import com.gesmio.havlook.device_detection.dto.DeviceInfo;

public interface AuthService {

    // =========================================================
    // CUSTOMER REGISTRATION
    // =========================================================

    RegisterResponse register(RegisterRequest request);

    RegisterResponse completeRegistration(String email, String phone);


    // =========================================================
    // SELLER REGISTRATION
    // =========================================================

    RegisterResponse registerSeller(SellerRegisterRequest request);

    void verifySellerEmailOtp(VerifyEmailOtpRequest request);

    void verifySellerPhoneOtpWidget(String phone, String accessToken);


    // =========================================================
    // LOGIN
    // =========================================================

    // Existing methods - retained for backward compatibility
    LoginResponse login(LoginRequest request);

    LoginResponse customerLogin(LoginRequest request);

    LoginResponse adminLogin(LoginRequest request);

    // Device-aware login methods
    LoginResponse login(LoginRequest request, DeviceInfo deviceInfo);

    LoginResponse customerLogin(LoginRequest request, DeviceInfo deviceInfo);

    LoginResponse adminLogin(LoginRequest request, DeviceInfo deviceInfo);


    // =========================================================
    // REFRESH TOKEN
    // =========================================================

    TokenRefreshResponse refreshAccessToken(RefreshTokenRequest request);


    // =========================================================
    // LOGOUT
    // =========================================================

    // Logout only the current device/session
    void logoutSession(Long userId, String sessionId);

    // Logout all active sessions for the user
    void logout(Long userId);


    // =========================================================
    // CUSTOMER EMAIL OTP
    // =========================================================

    void sendEmailOtp(SendEmailOtpRequest request);

    void verifyEmailOtp(VerifyEmailOtpRequest request);


    // =========================================================
    // CUSTOMER PHONE OTP
    // =========================================================

    void verifyPhoneOtpWidget(String phone, String accessToken);


    // =========================================================
    // FORGOT PASSWORD
    // =========================================================

    void forgotPassword(ForgotPasswordRequest request);


    // =========================================================
    // VERIFY RESET OTP
    // =========================================================

    String verifyResetOtp(VerifyResetOtpRequest request);


    // =========================================================
    // RESET PASSWORD
    // =========================================================

    void resetPassword(ResetPasswordRequest request);


    // =========================================================
    // SELLER PASSWORD RECOVERY
    // =========================================================

    void forgotSellerPassword(ForgotPasswordRequest request);

    String verifySellerResetOtp(VerifyResetOtpRequest request);

    void resetSellerPassword(ResetPasswordRequest request);
}
