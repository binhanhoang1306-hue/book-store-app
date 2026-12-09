package com.example.bookstore.repository.user;

import com.example.bookstore.model.User.AuthProvider;
import com.example.bookstore.model.UserOAuthAccount;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserOAuthAccountRepository extends JpaRepository<UserOAuthAccount, Long> {
    @EntityGraph(attributePaths = {"user", "user.roles"})
    Optional<UserOAuthAccount> findByProviderAndProviderId(
            AuthProvider provider,
            String providerId
    );

    Optional<UserOAuthAccount> findByUser_IdAndProvider(Long userId, AuthProvider provider);

    List<UserOAuthAccount> findAllByUser_Id(Long userId);
}
