package com.transcendence.chess.user;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// An entity is a Java class mapped to a table. Each field maps to a column.
// "users" (plural) because "user" is a reserved word in PostgreSQL.
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // the DB generates the id (BIGSERIAL)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, unique = true)
    private String username;

    // Nullable: accounts created through OAuth have no local password.
    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "oauth_provider")
    private String oauthProvider;

    @Column(name = "oauth_subject")
    private String oauthSubject;

    // The TOTP secret, encrypted (see SecretCipher). Never the clear text.
    @Column(name = "totp_secret_enc")
    private String totpSecretEnc;

    @Column(name = "totp_enabled", nullable = false)
    private boolean totpEnabled;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    // JPA requires a no-argument constructor.
    protected User() {}

    public User(String email, String username, String passwordHash) {
        this.email = email;
        this.username = username;
        this.passwordHash = passwordHash;
    }

    // Factory method for accounts that come from an external provider (no password).
    public static User fromOAuth(String email, String username, String provider, String subject) {
        User user = new User();
        user.email = email;
        user.username = username;
        user.oauthProvider = provider;
        user.oauthSubject = subject;
        return user;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getOauthProvider() { return oauthProvider; }
    public String getOauthSubject() { return oauthSubject; }
    public String getAvatarUrl() { return avatarUrl; }
    public Instant getCreatedAt() { return createdAt; }

    // The secret is stored but 2FA stays off until the user confirms a valid code.
    public void storeTotpSecret(String encryptedSecret) {
        this.totpSecretEnc = encryptedSecret;
        this.totpEnabled = false;
    }

    public void enableTotp() { this.totpEnabled = true; }

    public void disableTotp() {
        this.totpSecretEnc = null;
        this.totpEnabled = false;
    }

    public String getTotpSecretEnc() { return totpSecretEnc; }
    public boolean isTotpEnabled() { return totpEnabled; }
}
