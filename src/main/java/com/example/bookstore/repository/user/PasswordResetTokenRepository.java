package com.example.bookstore.repository.user;

import com.example.bookstore.model.PasswordResetToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByToken(String token);

    boolean existsByToken(String token);

    void deleteByUserId(Long userId);
}
