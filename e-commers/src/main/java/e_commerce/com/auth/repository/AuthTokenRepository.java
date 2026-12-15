package e_commerce.com.auth.repository;

import e_commerce.com.auth.entity.AuthToken;
import e_commerce.com.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {

    Optional<AuthToken> findTopByUserAndTokenTypeAndUsedFalseOrderByCreatedAtDesc(
            User user,
            AuthToken.TokenType tokenType
    );

    Optional<AuthToken> findByTokenCodeAndTokenTypeAndUsedFalse(
            String tokenCode,
            AuthToken.TokenType tokenType
    );

    void deleteByUserAndTokenType(User user, AuthToken.TokenType tokenType);
}
