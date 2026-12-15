package e_commerce.com.security.oauth2;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Configuration
public class OAuth2ClientConfig {

    @Value("${app.oauth2.google.client-id:}")
    private String googleClientId;

    @Value("${app.oauth2.google.client-secret:}")
    private String googleClientSecret;

    @Value("${app.oauth2.github.client-id:}")
    private String githubClientId;

    @Value("${app.oauth2.github.client-secret:}")
    private String githubClientSecret;

    public boolean isGoogleEnabled() {
        return !googleClientId.isBlank() && !googleClientSecret.isBlank();
    }

    public boolean isGithubEnabled() {
        return !githubClientId.isBlank() && !githubClientSecret.isBlank();
    }

    @Bean
    public ClientRegistrationRepository clientRegistrationRepository() {
        Map<String, ClientRegistration> registrations = new ConcurrentHashMap<>();

        if (isGoogleEnabled()) {
            registrations.put("google", CommonOAuth2Provider.GOOGLE.getBuilder("google")
                    .clientId(googleClientId.trim())
                    .clientSecret(googleClientSecret.trim())
                    .scope("profile", "email")
                    .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                    .build());
        }

        if (isGithubEnabled()) {
            registrations.put("github", CommonOAuth2Provider.GITHUB.getBuilder("github")
                    .clientId(githubClientId.trim())
                    .clientSecret(githubClientSecret.trim())
                    .scope("read:user", "user:email")
                    .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                    .build());
        }

        return registrations::get;
    }
}
