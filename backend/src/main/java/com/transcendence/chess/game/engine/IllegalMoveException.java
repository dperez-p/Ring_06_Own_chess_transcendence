package com.transcendence.chess.game.engine;

// Thrown when a proposed move is not legal in the given position.
public class IllegalMoveException extends RuntimeException {
    public IllegalMoveException(String message) {
        super(message);
    }
}
