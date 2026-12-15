package e_commerce.com.auth.service;

import e_commerce.com.auth.dto.*;
import e_commerce.com.auth.entity.AuthToken;
import e_commerce.com.auth.entity.RefreshToken;
import e_commerce.com.auth.repository.AuthTokenRepository;
import e_commerce.com.common.enums.AuthProvider;
import e_commerce.com.common.enums.Role;
import e_commerce.com.common.exception.BadRequestException;
import e_commerce.com.common.exception.ResourceNotFoundException;
import e_commerce.com.common.exception.UnauthorizedException;
import e_commerce.com.common.util.SecurityUtils;
import e_commerce.com.common.util.TokenCryptoUtils;
import e_commerce.com.security.jwt.JwtService;
import e_commerce.com.user.entity.User;
import e_commerce.com.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int MAX_OTP_ATTEMPTS = 5;
    private static final int LOCK_DURATION_MINUTES = 15;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final AuthTokenRepository authTokenRepository;

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    @Value("${app.auth.return-dev-otp:true}")
    private boolean returnDevOtp;

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public LoginResponse login(LoginRequest request, String deviceInfo, String ipAddress) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        User user = userRepository
                .findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new UnauthorizedException("Invalid email or password"));

        if (Boolean.FALSE.equals(user.getActive())) {
            throw new UnauthorizedException("Your account has been suspended. Please contact support.");
        }

        if (user.isAccountLocked()) {
            long minsLeft = Math.max(1, Duration.between(LocalDateTime.now(), user.getLockedUntil()).toMinutes() + 1);
            throw new UnauthorizedException(
                    "Account temporarily locked after multiple failed attempts. Try again in " + minsLeft + " minute(s)."
            );
        }

        if (user.getPassword() == null || user.getPassword().isBlank()) {
            String providerName = user.getAuthProvider() != null ? user.getAuthProvider().name() : "social";
            throw new UnauthorizedException(
                    "This account uses " + providerName + " sign-in. Please continue with " + providerName
                            + " or reset your password to set a local password."
            );
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            int attempts = (user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts()) + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_DURATION_MINUTES));
                log.warn("Account {} locked for {} minutes due to {} failed login attempts",
                        normalizedEmail, LOCK_DURATION_MINUTES, attempts);
            }
            userRepository.save(user);
            throw new UnauthorizedException("Invalid email or password");
        }

        if ((user.getFailedLoginAttempts() != null && user.getFailedLoginAttempts() > 0)
                || user.getLockedUntil() != null) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
        }

        String accessToken = jwtService.generateToken(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user, deviceInfo, ipAddress);

        return LoginResponse.builder()
                .token(accessToken)
                .tokenType("Bearer")
                .expiresIn(jwtExpiration)
                .role(user.getRole().name())
                .refreshToken(refreshToken.getClientToken())
                .emailVerified(Boolean.TRUE.equals(user.getEmailVerified()))
                .build();
    }

    @Override
    public RegisterResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new BadRequestException("Email already in use");
        }

        User user = User.builder()
                .name(request.getName().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.ROLE_USER)
                .authProvider(AuthProvider.LOCAL)
                .emailVerified(false)
                .failedLoginAttempts(0)
                .tokenVersion(0)
                .active(true)
                .build();

        User savedUser = userRepository.save(user);
        String verifyOtp = issueOtp(savedUser, AuthToken.TokenType.EMAIL_VERIFY, Duration.ofHours(24));
        if (returnDevOtp) {
            log.info("Generated dev email verification code for {}: {}", normalizedEmail, verifyOtp);
        }

        return RegisterResponse.builder()
                .id(savedUser.getId())
                .name(savedUser.getName())
                .email(savedUser.getEmail())
                .role(savedUser.getRole().name())
                .emailVerified(false)
                .devVerificationOtp(returnDevOtp ? verifyOtp : null)
                .build();
    }

    @Override
    public RefreshTokenResponse refreshToken(RefreshTokenRequest request, String deviceInfo, String ipAddress) {
        RefreshToken refreshToken = refreshTokenService.validateRefreshToken(request.getRefreshToken());
        User user = refreshToken.getUser();
        if (Boolean.FALSE.equals(user.getActive()) || user.isAccountLocked()) {
            refreshTokenService.deleteToken(refreshToken);
            throw new UnauthorizedException("Session revoked because this account is locked or suspended.");
        }

        String newAccessToken = jwtService.generateToken(user);
        RefreshToken rotatedToken = refreshTokenService.rotateRefreshToken(refreshToken, deviceInfo, ipAddress);

        return RefreshTokenResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(rotatedToken.getClientToken())
                .tokenType("Bearer")
                .expiresIn(jwtExpiration)
                .build();
    }

    @Override
    public void logout(RefreshTokenRequest request) {
        try {
            RefreshToken refreshToken = refreshTokenService.validateRefreshToken(request.getRefreshToken());
            refreshTokenService.deleteToken(refreshToken);
        } catch (UnauthorizedException | BadRequestException ignored) {
            // Logout is intentionally idempotent for already-revoked or expired tokens
        }
    }

    @Override
    public void logoutAll() {
        User user = getCurrentUser();
        user.incrementTokenVersion();
        userRepository.save(user);
        refreshTokenService.deleteByUser(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SessionResponse> getActiveSessions() {
        User user = getCurrentUser();
        return refreshTokenService.getActiveSessions(user)
                .stream()
                .map(rt -> SessionResponse.builder()
                        .id(rt.getId())
                        .deviceInfo(rt.getDeviceInfo())
                        .ipAddress(rt.getIpAddress())
                        .createdAt(rt.getCreatedAt())
                        .expiryDate(rt.getExpiryDate())
                        .build())
                .toList();
    }

    @Override
    public void revokeSession(Long sessionId) {
        User user = getCurrentUser();
        refreshTokenService.revokeSession(sessionId, user);
    }

    @Override
    @Transactional(noRollbackFor = BadRequestException.class)
    public void verifyEmail(VerifyEmailRequest request) {
        User user = getCurrentUser();
        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            return;
        }

        AuthToken token = validateOtp(user, AuthToken.TokenType.EMAIL_VERIFY, request.getOtp());
        token.setUsed(true);
        authTokenRepository.save(token);

        user.setEmailVerified(true);
        userRepository.save(user);
    }

    @Override
    public OtpDispatchResponse resendVerification() {
        User user = getCurrentUser();
        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new BadRequestException("Email is already verified");
        }
        String otp = issueOtp(user, AuthToken.TokenType.EMAIL_VERIFY, Duration.ofHours(24));
        if (returnDevOtp) {
            log.info("Resent dev email verification code for {}: {}", user.getEmail(), otp);
        }

        return OtpDispatchResponse.builder()
                .message("Verification code sent to your email.")
                .devPreviewOtp(returnDevOtp ? otp : null)
                .build();
    }

    @Override
    public OtpDispatchResponse forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        String devOtp = null;

        User user = userRepository.findByEmail(normalizedEmail).orElse(null);
        if (user != null && !Boolean.FALSE.equals(user.getActive())) {
            String otp = issueOtp(user, AuthToken.TokenType.PASSWORD_RESET, Duration.ofMinutes(15));
            if (returnDevOtp) {
                log.info("Dev password reset code generated for {}: {}", normalizedEmail, otp);
                devOtp = otp;
            }
        }

        return OtpDispatchResponse.builder()
                .message("If an account exists for this email, a 6-digit password reset code has been sent.")
                .devPreviewOtp(devOtp)
                .build();
    }

    @Override
    @Transactional(noRollbackFor = BadRequestException.class)
    public void resetPassword(ResetPasswordRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BadRequestException("Invalid or expired reset code"));

        AuthToken token = validateOtp(user, AuthToken.TokenType.PASSWORD_RESET, request.getOtp());
        token.setUsed(true);
        authTokenRepository.save(token);

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.incrementTokenVersion();
        userRepository.save(user);

        // Revoke all active refresh sessions and prior JWTs when password is reset
        refreshTokenService.deleteByUser(user);
    }

    @Override
    public void changePassword(ChangePasswordRequest request) {
        User user = getCurrentUser();

        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new BadRequestException(
                    "Social login accounts do not have a current password. Use Forgot Password to set a local password."
            );
        }

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("New password must be different from current password");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.incrementTokenVersion();
        userRepository.save(user);

        // Revoke active refresh tokens and prior JWTs so stolen sessions cannot continue
        refreshTokenService.deleteByUser(user);
    }

    @Override
    public LoginResponse exchangeOAuthCode(OAuth2ExchangeRequest request, String deviceInfo, String ipAddress) {
        String hashedCode = TokenCryptoUtils.sha256Hex(request.getCode().trim());
        AuthToken token = authTokenRepository
                .findByTokenCodeAndTokenTypeAndUsedFalse(hashedCode, AuthToken.TokenType.OAUTH_EXCHANGE)
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired social login code"));

        token.setUsed(true);
        authTokenRepository.save(token);

        if (token.isExpired()) {
            throw new UnauthorizedException("Social login session expired. Please sign in again.");
        }

        User user = token.getUser();
        if (Boolean.FALSE.equals(user.getActive()) || user.isAccountLocked()) {
            throw new UnauthorizedException("Your account is locked or suspended.");
        }

        String accessToken = jwtService.generateToken(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user, deviceInfo, ipAddress);

        return LoginResponse.builder()
                .token(accessToken)
                .tokenType("Bearer")
                .expiresIn(jwtExpiration)
                .role(user.getRole().name())
                .refreshToken(refreshToken.getClientToken())
                .emailVerified(Boolean.TRUE.equals(user.getEmailVerified()))
                .build();
    }

    private String issueOtp(User user, AuthToken.TokenType type, Duration ttl) {
        authTokenRepository.deleteByUserAndTokenType(user, type);
        authTokenRepository.flush();

        String rawOtp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        AuthToken token = AuthToken.builder()
                .user(user)
                .tokenCode(passwordEncoder.encode(rawOtp))
                .tokenType(type)
                .expiresAt(LocalDateTime.now().plus(ttl))
                .used(false)
                .failedAttempts(0)
                .build();

        authTokenRepository.save(token);
        return rawOtp;
    }

    private AuthToken validateOtp(User user, AuthToken.TokenType type, String rawOtp) {
        AuthToken token = authTokenRepository
                .findTopByUserAndTokenTypeAndUsedFalseOrderByCreatedAtDesc(user, type)
                .orElseThrow(() -> new BadRequestException("Invalid or expired verification code"));

        if (token.isExpired()) {
            token.setUsed(true);
            authTokenRepository.save(token);
            throw new BadRequestException("Verification code has expired. Please request a new one.");
        }

        if (!passwordEncoder.matches(rawOtp.trim(), token.getTokenCode())) {
            int attempts = token.safeFailedAttempts() + 1;
            token.setFailedAttempts(attempts);
            if (attempts >= MAX_OTP_ATTEMPTS) {
                token.setUsed(true);
                authTokenRepository.save(token);
                throw new BadRequestException("Too many invalid verification attempts. Please request a new code.");
            }
            authTokenRepository.save(token);
            throw new BadRequestException(
                    "Invalid verification code (" + (MAX_OTP_ATTEMPTS - attempts) + " attempt(s) remaining)"
            );
        }

        return token;
    }

    private User getCurrentUser() {
        String email = SecurityUtils.getCurrentUserEmail();
        if (email == null) {
            throw new UnauthorizedException("Authentication required");
        }
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
