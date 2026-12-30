package com.transcendence.chess.game;

public record MoveResponse(int number, String from, String to, String promotion, String fen) {

    public static MoveResponse from(GameMove m) {
        return new MoveResponse(m.getMoveNumber(), m.getFromSquare(), m.getToSquare(),
                m.getPromotion(), m.getFenAfter());
    }
}
