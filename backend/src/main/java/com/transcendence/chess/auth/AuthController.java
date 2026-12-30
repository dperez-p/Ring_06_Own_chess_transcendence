package com.transcendence.chess.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.from(authService.register(request));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    // Second step of a 2FA login: temporary token + code -> real session token.
    @PostMapping("/login/2fa")
    public AuthResponse loginWithMfa(@Valid @RequestBody MfaLoginRequest request) {
        return authService.loginWithMfa(request.mfaToken(), request.code());
    }

    // Protected endpoint: returns the user the token belongs to.
    // @AuthenticationPrincipal injects what our filter stored as principal (the user id).
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Long userId) {
        return UserResponse.from(authService.getUser(userId));
    }
}
