package com.transcendence.chess.auth;

// What login returns. Two possible shapes:
//  - normal login:      token + user, mfaRequired = false
//  - 2FA still pending: token = null, user = null, mfaRequired = true, plus a short-lived mfaToken
public record AuthResponse(String token, UserResponse user, boolean mfaRequired, String mfaToken) {

    // Normal login (keeps the old two-argument form working).
    public AuthResponse(String token, UserResponse user) {
        this(token, user, false, null);
    }

    // First step of a 2FA login: no session yet.
    public static AuthResponse mfaChallenge(String mfaToken) {
        return new AuthResponse(null, null, true, mfaToken);
    }
}
