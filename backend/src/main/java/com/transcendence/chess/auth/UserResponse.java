package com.transcendence.chess.auth;

import com.transcendence.chess.user.User;

// What we send back. Note that it has NO password field.
public record UserResponse(Long id, String email, String username) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getUsername());
    }
}
