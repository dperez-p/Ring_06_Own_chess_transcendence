package com.transcendence.chess.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// A record is an immutable data class. This is the JSON the client must send.
public record RegisterRequest(
        @NotBlank @Email @Size(max = 255)
        String email,

        @NotBlank @Size(min = 3, max = 50)
        @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "only letters, numbers and underscore")
        String username,

        // BCrypt only uses the first 72 bytes, so we cap the length.
        @NotBlank @Size(min = 8, max = 72)
        String password
) {}
