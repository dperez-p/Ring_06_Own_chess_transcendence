package com.transcendence.chess.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

// No implementation needed: Spring Data generates it at startup.
// The method names are parsed into SQL queries.
public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    Optional<User> findByEmail(String email);

    // Finds an account created through an external provider ("google", "42").
    Optional<User> findByOauthProviderAndOauthSubject(String oauthProvider, String oauthSubject);
}
