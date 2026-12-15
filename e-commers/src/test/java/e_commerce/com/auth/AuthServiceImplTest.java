package e_commerce.com.auth;

import e_commerce.com.auth.dto.*;
import e_commerce.com.auth.entity.AuthToken;
import e_commerce.com.auth.entity.RefreshToken;
import e_commerce.com.auth.repository.AuthTokenRepository;
import e_commerce.com.auth.service.AuthServiceImpl;
import e_commerce.com.auth.service.RefreshTokenService;
import e_commerce.com.common.enums.Role;
import e_commerce.com.common.exception.BadRequestException;
import e_commerce.com.common.exception.UnauthorizedException;
import e_commerce.com.security.jwt.JwtService;
import e_commerce.com.user.entity.User;
import e_commerce.com.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests")
class AuthServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private AuthTokenRepository authTokenRepository;

    @InjectMocks
    private AuthServiceImpl authService;

    private User mockUser;
    private RefreshToken mockRefreshToken;

    @BeforeEach
    void setUp() {
        mockUser = User.builder()
                .id(1L)
                .name("John Doe")
                .email("john@example.com")
                .password("$2a$10$hashedPassword")
                .role(Role.ROLE_USER)
                .build();

        mockRefreshToken = RefreshToken.builder()
                .id(1L)
                .token("mock-refresh-token-uuid")
                .user(mockUser)
                .expiryDate(Instant.now().plusSeconds(604800))
                .build();
    }

    // ─── Login Tests ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("login() - should return token when credentials are valid")
    void login_ValidCredentials_ReturnsLoginResponse() {
        // Given
        LoginRequest request = new LoginRequest();
        request.setEmail("john@example.com");
        request.setPassword("password123");

        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(mockUser));
        given(passwordEncoder.matches("password123", mockUser.getPassword())).willReturn(true);
        given(jwtService.generateToken(mockUser)).willReturn("mock-jwt-token");
        given(refreshTokenService.createRefreshToken(mockUser, "Web Browser", "127.0.0.1")).willReturn(mockRefreshToken);

        // When
        LoginResponse response = authService.login(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("mock-jwt-token");
        assertThat(response.getRefreshToken()).isEqualTo("mock-refresh-token-uuid");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getRole()).isEqualTo("ROLE_USER");
    }

    @Test
    @DisplayName("login() - should throw UnauthorizedException when email not found")
    void login_InvalidEmail_ThrowsUnauthorizedException() {
        // Given
        LoginRequest request = new LoginRequest();
        request.setEmail("unknown@example.com");
        request.setPassword("password123");

        given(userRepository.findByEmail("unknown@example.com")).willReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    @DisplayName("login() - should throw UnauthorizedException when password is wrong")
    void login_WrongPassword_ThrowsUnauthorizedException() {
        // Given
        LoginRequest request = new LoginRequest();
        request.setEmail("john@example.com");
        request.setPassword("wrongPassword");

        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(mockUser));
        given(passwordEncoder.matches("wrongPassword", mockUser.getPassword())).willReturn(false);

        // When / Then
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }

    // ─── Register Tests ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("register() - should register new user successfully")
    void register_NewEmail_ReturnsRegisterResponse() {
        // Given
        RegisterRequest request = new RegisterRequest();
        request.setName("Jane Doe");
        request.setEmail("jane@example.com");
        request.setPassword("securePassword1");

        given(userRepository.existsByEmail("jane@example.com")).willReturn(false);
        given(passwordEncoder.encode("securePassword1")).willReturn("$2a$10$encodedPwd");
        given(userRepository.save(any(User.class))).willReturn(
                User.builder().id(2L).name("Jane Doe").email("jane@example.com")
                        .role(Role.ROLE_USER).build()
        );

        // When
        RegisterResponse response = authService.register(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("jane@example.com");
        assertThat(response.getRole()).isEqualTo("ROLE_USER");
        then(userRepository).should().save(any(User.class));
    }

    @Test
    @DisplayName("register() - should throw BadRequestException when email already in use")
    void register_DuplicateEmail_ThrowsBadRequestException() {
        // Given
        RegisterRequest request = new RegisterRequest();
        request.setName("John Doe");
        request.setEmail("john@example.com");
        request.setPassword("password123");

        given(userRepository.existsByEmail("john@example.com")).willReturn(true);

        // When / Then
        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Email already in use");

        then(userRepository).should(never()).save(any(User.class));
    }

    // ─── Refresh & Logout Tests ──────────────────────────────────────────────────

    @Test
    @DisplayName("refreshToken() - should rotate refresh token and issue new access token")
    void refreshToken_ValidToken_RotatesAndReturnsTokens() {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("mock-refresh-token-uuid");

        RefreshToken rotated = RefreshToken.builder()
                .id(2L)
                .token("new-rotated-refresh-token")
                .user(mockUser)
                .expiryDate(Instant.now().plusSeconds(604800))
                .build();

        given(refreshTokenService.validateRefreshToken("mock-refresh-token-uuid"))
                .willReturn(mockRefreshToken);
        given(jwtService.generateToken(mockUser)).willReturn("new-access-jwt");
        given(refreshTokenService.rotateRefreshToken(mockRefreshToken, "Web Browser", "127.0.0.1"))
                .willReturn(rotated);

        RefreshTokenResponse response = authService.refreshToken(request);

        assertThat(response.getAccessToken()).isEqualTo("new-access-jwt");
        assertThat(response.getRefreshToken()).isEqualTo("new-rotated-refresh-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
    }

    @Test
    @DisplayName("logout() - should delete user refresh tokens")
    void logout_ValidToken_DeletesUserTokens() {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("mock-refresh-token-uuid");

        given(refreshTokenService.validateRefreshToken("mock-refresh-token-uuid"))
                .willReturn(mockRefreshToken);

        authService.logout(request);

        then(refreshTokenService).should().deleteToken(mockRefreshToken);
    }

    @Test
    @DisplayName("login() - should lock account after 5 consecutive failed attempts")
    void login_FiveFailures_LocksAccount() {
        mockUser.setFailedLoginAttempts(4);
        LoginRequest request = new LoginRequest();
        request.setEmail("john@example.com");
        request.setPassword("wrong");

        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(mockUser));
        given(passwordEncoder.matches("wrong", mockUser.getPassword())).willReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(UnauthorizedException.class);

        assertThat(mockUser.getFailedLoginAttempts()).isEqualTo(5);
        assertThat(mockUser.getLockedUntil()).isNotNull();
        assertThat(mockUser.isAccountLocked()).isTrue();
    }

    @Test
    @DisplayName("forgotPassword() + resetPassword() - should update password and clear active sessions")
    void forgotAndResetPassword_ValidOtp_UpdatesPasswordAndRevokesSessions() {
        ForgotPasswordRequest forgotReq = new ForgotPasswordRequest();
        forgotReq.setEmail("john@example.com");

        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(mockUser));
        given(passwordEncoder.encode(anyString())).willReturn("encoded-otp-or-pwd");

        OtpDispatchResponse dispatch = authService.forgotPassword(forgotReq);
        assertThat(dispatch.getMessage()).contains("password reset code");

        AuthToken savedToken = AuthToken.builder()
                .user(mockUser)
                .tokenCode("encoded-otp")
                .tokenType(AuthToken.TokenType.PASSWORD_RESET)
                .expiresAt(java.time.LocalDateTime.now().plusMinutes(10))
                .used(false)
                .build();

        ResetPasswordRequest resetReq = new ResetPasswordRequest();
        resetReq.setEmail("john@example.com");
        resetReq.setOtp("123456");
        resetReq.setNewPassword("NewStrong1");

        given(authTokenRepository.findTopByUserAndTokenTypeAndUsedFalseOrderByCreatedAtDesc(
                mockUser, AuthToken.TokenType.PASSWORD_RESET
        )).willReturn(Optional.of(savedToken));
        given(passwordEncoder.matches("123456", "encoded-otp")).willReturn(true);

        authService.resetPassword(resetReq);

        assertThat(savedToken.getUsed()).isTrue();
        assertThat(mockUser.safeTokenVersion()).isEqualTo(1);
        then(refreshTokenService).should().deleteByUser(mockUser);
    }

    @Test
    @DisplayName("login() - should reject suspended account")
    void login_SuspendedUser_ThrowsUnauthorizedException() {
        mockUser.setActive(false);
        LoginRequest request = new LoginRequest();
        request.setEmail("john@example.com");
        request.setPassword("Password123");

        given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(mockUser));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("suspended");
    }

    @Test
    @DisplayName("logoutAll() - should increment tokenVersion and revoke all refresh sessions")
    void logoutAll_ValidUser_BumpsTokenVersionAndClearsSessions() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("john@example.com", null, java.util.List.of())
        );
        try {
            given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(mockUser));

            authService.logoutAll();

            assertThat(mockUser.safeTokenVersion()).isEqualTo(1);
            then(userRepository).should().save(mockUser);
            then(refreshTokenService).should().deleteByUser(mockUser);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    @DisplayName("verifyEmail() - should invalidate OTP after 5 wrong guesses")
    void verifyEmail_FiveWrongOtps_MarksTokenUsed() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("john@example.com", null, java.util.List.of())
        );
        try {
            AuthToken otpToken = AuthToken.builder()
                    .user(mockUser)
                    .tokenCode("encoded-otp")
                    .tokenType(AuthToken.TokenType.EMAIL_VERIFY)
                    .expiresAt(java.time.LocalDateTime.now().plusHours(1))
                    .used(false)
                    .failedAttempts(4)
                    .build();

            VerifyEmailRequest req = new VerifyEmailRequest();
            req.setOtp("000000");

            given(userRepository.findByEmail("john@example.com")).willReturn(Optional.of(mockUser));
            given(authTokenRepository.findTopByUserAndTokenTypeAndUsedFalseOrderByCreatedAtDesc(
                    mockUser, AuthToken.TokenType.EMAIL_VERIFY
            )).willReturn(Optional.of(otpToken));
            given(passwordEncoder.matches("000000", "encoded-otp")).willReturn(false);

            assertThatThrownBy(() -> authService.verifyEmail(req))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Too many invalid verification attempts");

            assertThat(otpToken.getFailedAttempts()).isEqualTo(5);
            assertThat(otpToken.getUsed()).isTrue();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    @DisplayName("exchangeOAuthCode() - should return JWT + refresh token for valid one-time code")
    void exchangeOAuthCode_ValidCode_ReturnsLoginResponse() {
        String rawCode = "sample-oauth-code";
        String hashed = e_commerce.com.common.util.TokenCryptoUtils.sha256Hex(rawCode);
        AuthToken exchangeToken = AuthToken.builder()
                .user(mockUser)
                .tokenCode(hashed)
                .tokenType(AuthToken.TokenType.OAUTH_EXCHANGE)
                .expiresAt(java.time.LocalDateTime.now().plusMinutes(2))
                .used(false)
                .build();

        OAuth2ExchangeRequest req = new OAuth2ExchangeRequest();
        req.setCode(rawCode);

        given(authTokenRepository.findByTokenCodeAndTokenTypeAndUsedFalse(
                hashed, AuthToken.TokenType.OAUTH_EXCHANGE
        )).willReturn(Optional.of(exchangeToken));
        given(jwtService.generateToken(mockUser)).willReturn("oauth-jwt-token");
        given(refreshTokenService.createRefreshToken(mockUser, "Web Browser", "127.0.0.1"))
                .willReturn(mockRefreshToken);

        LoginResponse response = authService.exchangeOAuthCode(req, "Web Browser", "127.0.0.1");

        assertThat(response.getToken()).isEqualTo("oauth-jwt-token");
        assertThat(exchangeToken.getUsed()).isTrue();
    }
}
