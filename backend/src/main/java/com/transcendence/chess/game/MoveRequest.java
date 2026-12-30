package com.transcendence.chess.game;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

// What the client sends to play a move. Validated before reaching the service.
public record MoveRequest(
        @NotBlank @Pattern(regexp = "^[a-hA-H][1-8]$", message = "must be a square like e2")
        String from,

        @NotBlank @Pattern(regexp = "^[a-hA-H][1-8]$", message = "must be a square like e4")
        String to,

        // Only for promotions: Q, R, B or N. Omit it otherwise.
        @Pattern(regexp = "^[QRBNqrbn]$", message = "must be Q, R, B or N")
        String promotion
) {}
