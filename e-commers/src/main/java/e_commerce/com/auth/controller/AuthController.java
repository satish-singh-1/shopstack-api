package e_commerce.com.auth.controller;

import e_commerce.com.auth.dto.*;
import e_commerce.com.auth.service.AuthService;
import e_commerce.com.common.response.ApiResponse;
import e_commerce.com.common.util.ClientRequestUtils;
import e_commerce.com.security.oauth2.OAuth2ClientConfig;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final OAuth2ClientConfig oAuth2ClientConfig;

    @Value("${app.security.trust-forward-headers:false}")
    private boolean trustForwardHeaders;

    /** Login — returns access token + per-device refresh token */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(
                authService.login(
                        request,
                        ClientRequestUtils.extractUserAgent(httpRequest),
                        ClientRequestUtils.extractClientIp(httpRequest, trustForwardHeaders)
                )
        );
    }

    /** Register — creates a new user with ROLE_USER and issues verification code */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        RegisterResponse response = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "User registered successfully", response));
    }

    /** Rotate refresh token and issue a fresh access token */
    @PostMapping("/refresh")
    public ResponseEntity<RefreshTokenResponse> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(
                authService.refreshToken(
                        request,
                        ClientRequestUtils.extractUserAgent(httpRequest),
                        ClientRequestUtils.extractClientIp(httpRequest, trustForwardHeaders)
                )
        );
    }

    /** Logout current device session */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        authService.logout(request);
        return ResponseEntity.ok(
                new ApiResponse<>(true, "Logged out successfully", null)
        );
    }

    /** Logout from all active sessions/devices */
    @PostMapping("/logout-all")
    public ResponseEntity<ApiResponse<Void>> logoutAll() {
        authService.logoutAll();
        return ResponseEntity.ok(
                new ApiResponse<>(true, "Signed out of all devices", null)
        );
    }

    /** List active refresh sessions for authenticated user */
    @GetMapping("/sessions")
    public ResponseEntity<ApiResponse<List<SessionResponse>>> getSessions() {
        return ResponseEntity.ok(
                new ApiResponse<>(true, "Active sessions fetched", authService.getActiveSessions())
        );
    }

    /** Revoke a specific active session */
    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<ApiResponse<Void>> revokeSession(@PathVariable Long sessionId) {
        authService.revokeSession(sessionId);
        return ResponseEntity.ok(
                new ApiResponse<>(true, "Session revoked", null)
        );
    }

    /** Verify authenticated user's email with 6-digit OTP */
    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request
    ) {
        authService.verifyEmail(request);
        return ResponseEntity.ok(
                new ApiResponse<>(true, "Email verified successfully", null)
        );
    }

    /** Resend email verification OTP to authenticated user */
    @PostMapping("/resend-verification")
    public ResponseEntity<ApiResponse<OtpDispatchResponse>> resendVerification() {
        return ResponseEntity.ok(
                new ApiResponse<>(true, "Verification code dispatched", authService.resendVerification())
        );
    }

    /** Public — request a 6-digit password reset code */
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<OtpDispatchResponse>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {
        OtpDispatchResponse resp = authService.forgotPassword(request);
        return ResponseEntity.ok(
                new ApiResponse<>(true, resp.getMessage(), resp)
        );
    }

    /** Public — reset password using email + 6-digit OTP */
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
    ) {
        authService.resetPassword(request);
        return ResponseEntity.ok(
                new ApiResponse<>(true, "Password reset successfully. You can now sign in.", null)
        );
    }

    /** Authenticated — change current user's password */
    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(request);
        return ResponseEntity.ok(
                new ApiResponse<>(true, "Password updated successfully", null)
        );
    }

    /** Public — report which OAuth2 social login providers are configured */
    @GetMapping("/oauth2/providers")
    public ResponseEntity<ApiResponse<OAuth2ProvidersResponse>> getOAuthProviders() {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "OAuth2 provider availability fetched",
                        new OAuth2ProvidersResponse(
                                oAuth2ClientConfig.isGoogleEnabled(),
                                oAuth2ClientConfig.isGithubEnabled()
                        )
                )
        );
    }

    /** Public — exchange single-use OAuth2 callback code for JWT + refresh token */
    @PostMapping("/oauth2/exchange")
    public ResponseEntity<LoginResponse> exchangeOAuthCode(
            @Valid @RequestBody OAuth2ExchangeRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(
                authService.exchangeOAuthCode(
                        request,
                        ClientRequestUtils.extractUserAgent(httpRequest),
                        ClientRequestUtils.extractClientIp(httpRequest, trustForwardHeaders)
                )
        );
    }
}
