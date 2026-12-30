package com.transcendence.chess.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Second step of the login: the temporary token plus a 6-digit code or a recovery code.
public record MfaLoginRequest(
        @NotBlank String mfaToken,

        @NotBlank @Size(max = 32)
        String code
) {}
