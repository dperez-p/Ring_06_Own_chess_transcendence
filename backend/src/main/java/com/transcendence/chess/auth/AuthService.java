package com.transcendence.chess.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.transcendence.chess.common.ConflictException;
import com.transcendence.chess.common.TooManyRequestsException;
import com.transcendence.chess.common.UnauthorizedException;
import com.transcendence.chess.mfa.MfaService;
import com.transcendence.chess.user.User;
import com.transcendence.chess.user.UserRepository;

import io.jsonwebtoken.JwtException;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final MfaService mfaService;
    private final AttemptLimiter limiter;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService,
                       MfaService mfaService, AttemptLimiter limiter) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mfaService = mfaService;
        this.limiter = limiter;
    }

    public User register(RegisterRequest request) {
        // Normalize so "Ana@Mail.com" and "ana@mail.com" are the same account.
        String email = request.email().trim().toLowerCase();

        if (users.existsByEmail(email)) {
            throw new ConflictException("Email already in use");
        }
        if (users.existsByUsername(request.username())) {
            throw new ConflictException("Username already in use");
        }

        String hash = passwordEncoder.encode(request.password());
        return users.save(new User(email, request.username(), hash));
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();

        // The limit is per email, whether or not the account exists: otherwise a missing
        // limit would reveal which emails are registered.
        String key = "login:" + email;
        if (limiter.isBlocked(key)) {
            throw new TooManyRequestsException("Too many failed attempts. Try again later.");
        }

        // Same message for "unknown email" and "wrong password": we never tell an
        // attacker which of the two failed.
        User user = users.findByEmail(email)
                .filter(u -> u.getPasswordHash() != null
                        && passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElse(null);
        if (user == null) {
            limiter.recordFailure(key);
            throw new UnauthorizedException("Invalid email or password");
        }
        limiter.reset(key);

        // Password OK. With 2FA on, we do NOT give a session yet: only a short-lived token
        // that is good for nothing except the second step.
        if (user.isTotpEnabled()) {
            return AuthResponse.mfaChallenge(jwtService.generateMfaToken(user));
        }
        return new AuthResponse(jwtService.generateToken(user), UserResponse.from(user));
    }

    // Second step of a 2FA login.
    public AuthResponse loginWithMfa(String mfaToken, String code) {
        Long userId;
        try {
            userId = jwtService.parseMfaToken(mfaToken);
        } catch (JwtException | IllegalArgumentException e) {
            throw new UnauthorizedException("Login session expired, please log in again");
        }

        // A 6-digit code has only a million possibilities: guessing must be limited.
        String key = "mfa:" + userId;
        if (limiter.isBlocked(key)) {
            throw new TooManyRequestsException("Too many failed attempts. Try again later.");
        }
        if (!mfaService.verifyLoginCode(userId, code)) {
            limiter.recordFailure(key);
            throw new UnauthorizedException("Invalid code");
        }
        limiter.reset(key);

        User user = getUser(userId);
        return new AuthResponse(jwtService.generateToken(user), UserResponse.from(user));
    }

    public User getUser(Long id) {
        return users.findById(id)
                .orElseThrow(() -> new UnauthorizedException("User no longer exists"));
    }
}
