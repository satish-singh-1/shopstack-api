package e_commerce.com.security.oauth2;

import e_commerce.com.common.enums.AuthProvider;
import e_commerce.com.common.enums.Role;
import e_commerce.com.user.entity.User;
import e_commerce.com.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private static final String GITHUB_EMAILS_URL = "https://api.github.com/user/emails";
    private final UserRepository userRepository;
    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);
        String registrationId = userRequest.getClientRegistration().getRegistrationId().toLowerCase();

        AuthProvider provider = switch (registrationId) {
            case "google" -> AuthProvider.GOOGLE;
            case "github" -> AuthProvider.GITHUB;
            default -> throw new OAuth2AuthenticationException(
                    new OAuth2Error("unsupported_provider", "Unsupported OAuth2 provider: " + registrationId, null)
            );
        };

        Map<String, Object> attrs = new HashMap<>(oAuth2User.getAttributes());
        String email = extractEmail(provider, attrs, userRequest.getAccessToken().getTokenValue());
        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("missing_email", "Unable to retrieve a verified email from " + registrationId, null)
            );
        }
        String normalizedEmail = email.trim().toLowerCase();
        String providerId = extractProviderId(provider, attrs);
        String name = extractName(attrs, normalizedEmail);
        String avatarUrl = extractAvatarUrl(provider, attrs);

        User user = upsertOAuthUser(normalizedEmail, name, provider, providerId, avatarUrl);
        attrs.put("email", user.getEmail());

        return new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority(user.getRole().name())),
                attrs,
                "email"
        );
    }

    private User upsertOAuthUser(
            String email,
            String name,
            AuthProvider provider,
            String providerId,
            String avatarUrl
    ) {
        User existing = userRepository.findByEmail(email).orElse(null);
        if (existing != null) {
            if (Boolean.FALSE.equals(existing.getActive())) {
                throw new OAuth2AuthenticationException(
                        new OAuth2Error("account_suspended", "Your account has been suspended. Please contact support.", null)
                );
            }
            if (existing.isAccountLocked()) {
                throw new OAuth2AuthenticationException(
                        new OAuth2Error("account_locked", "Your account is temporarily locked.", null)
                );
            }
            existing.setEmailVerified(true);
            if (existing.getAuthProvider() == AuthProvider.LOCAL) {
                existing.setAuthProvider(provider);
                existing.setProviderId(providerId);
            }
            if (avatarUrl != null && (existing.getAvatarUrl() == null || existing.getAvatarUrl().isBlank())) {
                existing.setAvatarUrl(avatarUrl);
            }
            return userRepository.save(existing);
        }

        User created = User.builder()
                .name(name)
                .email(email)
                .password(null)
                .role(Role.ROLE_USER)
                .authProvider(provider)
                .providerId(providerId)
                .avatarUrl(avatarUrl)
                .emailVerified(true)
                .failedLoginAttempts(0)
                .tokenVersion(0)
                .active(true)
                .build();
        return userRepository.save(created);
    }

    private String extractEmail(AuthProvider provider, Map<String, Object> attrs, String accessToken) {
        Object email = attrs.get("email");
        if (email instanceof String s && !s.isBlank()) {
            return s;
        }
        if (provider == AuthProvider.GITHUB) {
            return fetchGithubPrimaryVerifiedEmail(accessToken);
        }
        return null;
    }

    private String fetchGithubPrimaryVerifiedEmail(String accessToken) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            headers.set("Accept", "application/vnd.github+json");
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    GITHUB_EMAILS_URL,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    new ParameterizedTypeReference<>() {}
            );
            List<Map<String, Object>> emails = response.getBody();
            if (emails == null) {
                return null;
            }
            return emails.stream()
                    .filter(e -> Boolean.TRUE.equals(e.get("verified")))
                    .sorted((a, b) -> Boolean.compare(
                            Boolean.TRUE.equals(b.get("primary")),
                            Boolean.TRUE.equals(a.get("primary"))
                    ))
                    .map(e -> (String) e.get("email"))
                    .findFirst()
                    .orElse(null);
        } catch (Exception ex) {
            log.warn("Failed to fetch primary email from GitHub API: {}", ex.getMessage());
            return null;
        }
    }

    private String extractProviderId(AuthProvider provider, Map<String, Object> attrs) {
        Object raw = provider == AuthProvider.GOOGLE ? attrs.get("sub") : attrs.get("id");
        return raw != null ? String.valueOf(raw) : null;
    }

    private String extractName(Map<String, Object> attrs, String fallbackEmail) {
        Object name = attrs.get("name");
        if (name instanceof String s && !s.isBlank()) {
            return s.trim();
        }
        Object login = attrs.get("login");
        if (login instanceof String s && !s.isBlank()) {
            return s.trim();
        }
        return fallbackEmail.split("@")[0];
    }

    private String extractAvatarUrl(AuthProvider provider, Map<String, Object> attrs) {
        Object pic = provider == AuthProvider.GOOGLE ? attrs.get("picture") : attrs.get("avatar_url");
        return pic instanceof String s ? s : null;
    }
}
