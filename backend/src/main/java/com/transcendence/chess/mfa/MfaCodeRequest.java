package com.transcendence.chess.mfa;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record MfaCodeRequest(
        @NotBlank @Pattern(regexp = "^\\d{6}$", message = "must be 6 digits")
        String code
) {}
