package com.transcendence.chess.common;

// Thrown when the request is well-formed but cannot be accepted (HTTP 400).
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
