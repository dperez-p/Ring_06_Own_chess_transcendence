package com.transcendence.chess.auth;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.transcendence.chess.user.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private static final long MFA_TOKEN_MINUTES = 5;

    private final SecretKey key;
    // A DIFFERENT key for the short-lived "password OK, code pending" token. A token signed
    // with it fails the normal signature check, so it can never be used as a session token.
    private final SecretKey mfaKey;
    private final long expirationMinutes;

    // @Value injects a property from application.yml (which reads the env variable).
    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-minutes}") long expirationMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.mfaKey = deriveKey(secret, "mfa-login");
        this.expirationMinutes = expirationMinutes;
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))   // "sub": who the token is about
                .claim("username", user.getUsername())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expirationMinutes, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    // Throws JwtException if the signature is wrong, the token is malformed or expired.
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Step 1 of a 2FA login: the password was right, the code is still missing.
    public String generateMfaToken(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("purpose", "mfa-login")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(MFA_TOKEN_MINUTES, ChronoUnit.MINUTES)))
                .signWith(mfaKey)
                .compact();
    }

    // Returns the user id. Throws JwtException if it is not a valid, unexpired MFA token
    // (a normal session token is rejected too: it is signed with the other key).
    public Long parseMfaToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(mfaKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return Long.valueOf(claims.getSubject());
    }

    // Derives a separate key for each purpose from the one secret we already have.
    private static SecretKey deriveKey(String secret, String purpose) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Keys.hmacShaKeyFor(mac.doFinal(purpose.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not derive the signing key", e);
        }
    }
}
