package com.transcendence.chess.common;

// Thrown when a client made too many failed attempts (HTTP 429).
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) {
        super(message);
    }
}
