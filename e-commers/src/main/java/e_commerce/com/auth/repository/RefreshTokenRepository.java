package e_commerce.com.auth.repository;

import e_commerce.com.auth.entity.RefreshToken;
import e_commerce.com.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByToken(String token);

    List<RefreshToken> findByUserOrderByCreatedAtDesc(User user);

    Optional<RefreshToken> findByIdAndUser(Long id, User user);

    void deleteByUser(User user);
}
