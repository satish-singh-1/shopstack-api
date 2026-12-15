package e_commerce.com.auth.service;

import e_commerce.com.auth.entity.RefreshToken;
import e_commerce.com.auth.repository.RefreshTokenRepository;
import e_commerce.com.common.exception.UnauthorizedException;
import e_commerce.com.common.util.TokenCryptoUtils;
import e_commerce.com.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshTokenExpiration;

    @Transactional
    public RefreshToken createRefreshToken(User user) {
        return createRefreshToken(user, "Unknown Device", "127.0.0.1");
    }

    @Transactional
    public RefreshToken createRefreshToken(User user, String deviceInfo, String ipAddress) {
        String rawToken = TokenCryptoUtils.generateOpaqueToken(32);
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(TokenCryptoUtils.sha256Hex(rawToken))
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
        String hashed = TokenCryptoUtils.sha256Hex(rawToken.trim());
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

    private String summarizeDevice(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Web Browser";
        }
        String ua = userAgent.trim();
        return ua.length() > 120 ? ua.substring(0, 120) : ua;
    }
}
