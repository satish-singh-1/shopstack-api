package e_commerce.com.auth.service;

import e_commerce.com.auth.entity.RefreshToken;
import e_commerce.com.auth.repository.RefreshTokenRepository;
import e_commerce.com.common.exception.UnauthorizedException;
import e_commerce.com.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshTokenExpiration;

    @Transactional
    public RefreshToken createRefreshToken(User user) {
        return createRefreshToken(user, "Unknown Device", "127.0.0.1");
    }

    @Transactional
    public RefreshToken createRefreshToken(User user, String deviceInfo, String ipAddress) {
        String rawToken = generateOpaqueToken();
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(sha256Hex(rawToken))
                .rawToken(rawToken)
                .expiryDate(Instant.now().plusMillis(refreshTokenExpiration))
                .deviceInfo(summarizeDevice(deviceInfo))
                .ipAddress(ipAddress)
                .createdAt(Instant.now())
                .build();

        RefreshToken saved = refreshTokenRepository.save(refreshToken);
        saved.setRawToken(rawToken);
        return saved;
    }

    @Transactional
    public RefreshToken rotateRefreshToken(RefreshToken existingToken, String deviceInfo, String ipAddress) {
        User user = existingToken.getUser();
        refreshTokenRepository.delete(existingToken);
        refreshTokenRepository.flush();
        return createRefreshToken(user, deviceInfo, ipAddress);
    }

    public RefreshToken validateRefreshToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new UnauthorizedException("Invalid refresh token");
        }
        String hashed = sha256Hex(rawToken.trim());
        RefreshToken refreshToken = refreshTokenRepository.findByToken(hashed)
                .orElseGet(() -> refreshTokenRepository.findByToken(rawToken.trim())
                        .orElseThrow(() -> new UnauthorizedException("Invalid or revoked refresh token")));

        if (refreshToken.isExpired()) {
            refreshTokenRepository.delete(refreshToken);
            throw new UnauthorizedException("Refresh token has expired. Please log in again.");
        }

        return refreshToken;
    }

    @Transactional(readOnly = true)
    public List<RefreshToken> getActiveSessions(User user) {
        return refreshTokenRepository.findByUserOrderByCreatedAtDesc(user)
                .stream()
                .filter(rt -> !rt.isExpired())
                .toList();
    }

    @Transactional
    public void revokeSession(Long sessionId, User user) {
        RefreshToken session = refreshTokenRepository.findByIdAndUser(sessionId, user)
                .orElseThrow(() -> new e_commerce.com.common.exception.ResourceNotFoundException("Session not found"));
        refreshTokenRepository.delete(session);
    }

    @Transactional
    public void deleteToken(RefreshToken token) {
        refreshTokenRepository.delete(token);
    }

    @Transactional
    public void deleteByUser(User user) {
        refreshTokenRepository.deleteByUser(user);
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

    private String summarizeDevice(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Web Browser";
        }
        String ua = userAgent.trim();
        return ua.length() > 120 ? ua.substring(0, 120) : ua;
    }
}
