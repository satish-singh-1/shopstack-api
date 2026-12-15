package e_commerce.com.security.oauth2;

import e_commerce.com.auth.entity.AuthToken;
import e_commerce.com.auth.repository.AuthTokenRepository;
import e_commerce.com.common.util.TokenCryptoUtils;
import e_commerce.com.user.entity.User;
import e_commerce.com.user.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final AuthTokenRepository authTokenRepository;
    private final HttpCookieOAuth2AuthorizationRequestRepository authorizationRequestRepository;

    @Value("${app.oauth2.frontend-redirect-uri:http://localhost:5173/oauth2/callback}")
    private String frontendRedirectUri;

    @Override
    @Transactional
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();
        String email = oAuth2User.getAttribute("email");

        User user = (email != null) ? userRepository.findByEmail(email.trim().toLowerCase()).orElse(null) : null;
        if (user == null) {
            String errUrl = UriComponentsBuilder.fromUriString(frontendRedirectUri)
                    .queryParam("error", "Unable to resolve authenticated user")
                    .build()
                    .toUriString();
            authorizationRequestRepository.removeAuthorizationRequest(request, response);
            getRedirectStrategy().sendRedirect(request, response, errUrl);
            return;
        }

        // Issue short-lived single-use opaque code so JWTs are never exposed in URL query strings
        authTokenRepository.deleteByUserAndTokenType(user, AuthToken.TokenType.OAUTH_EXCHANGE);
        authTokenRepository.flush();

        String rawCode = TokenCryptoUtils.generateOpaqueToken(32);
        AuthToken exchangeToken = AuthToken.builder()
                .user(user)
                .tokenCode(TokenCryptoUtils.sha256Hex(rawCode))
                .tokenType(AuthToken.TokenType.OAUTH_EXCHANGE)
                .expiresAt(LocalDateTime.now().plusMinutes(2))
                .used(false)
                .failedAttempts(0)
                .build();
        authTokenRepository.save(exchangeToken);

        authorizationRequestRepository.removeAuthorizationRequest(request, response);
        String targetUrl = UriComponentsBuilder.fromUriString(frontendRedirectUri)
                .queryParam("code", rawCode)
                .build()
                .toUriString();
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}
