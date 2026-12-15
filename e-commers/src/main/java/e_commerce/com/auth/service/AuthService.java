package e_commerce.com.auth.service;

import e_commerce.com.auth.dto.*;

import java.util.List;

public interface AuthService {

    default LoginResponse login(LoginRequest request) {
        return login(request, "Web Browser", "127.0.0.1");
    }

    LoginResponse login(LoginRequest request, String deviceInfo, String ipAddress);

    RegisterResponse register(RegisterRequest request);

    default RefreshTokenResponse refreshToken(RefreshTokenRequest request) {
        return refreshToken(request, "Web Browser", "127.0.0.1");
    }

    RefreshTokenResponse refreshToken(RefreshTokenRequest request, String deviceInfo, String ipAddress);

    void logout(RefreshTokenRequest request);

    void logoutAll();

    List<SessionResponse> getActiveSessions();

    void revokeSession(Long sessionId);

    void verifyEmail(VerifyEmailRequest request);

    OtpDispatchResponse resendVerification();

    OtpDispatchResponse forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);

    void changePassword(ChangePasswordRequest request);

    LoginResponse exchangeOAuthCode(OAuth2ExchangeRequest request, String deviceInfo, String ipAddress);
}
