package com.transcendence.chess.game.engine;

// What the engine returns after a valid move.
// winner is "WHITE" or "BLACK" only when status is CHECKMATE, otherwise null.
public record MoveResult(
        String fen,
        GameStatus status,
        String sideToMove,
        boolean check,
        String winner
) {}
