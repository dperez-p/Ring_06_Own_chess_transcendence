package com.transcendence.chess.common;

// Thrown when credentials are wrong (HTTP 401).
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message)
    {
        super(message);
    }
}
