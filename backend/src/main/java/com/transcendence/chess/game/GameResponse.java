package com.transcendence.chess.game;

import com.transcendence.chess.game.engine.GameStatus;

public record GameResponse(
        Long id,
        Long whiteId,
        Long blackId,
        GameStatus status,
        String fen,
        String turn,                 // "WHITE" or "BLACK"
        Long winnerId,
        boolean waitingForOpponent,
        String whiteName,
        String blackName             // null while waiting for an opponent
) {}
