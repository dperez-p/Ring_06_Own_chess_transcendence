package com.transcendence.chess.game.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChessEngineTest {

    private final ChessEngine engine = new ChessEngine();

    @Test
    void startingPositionHasTwentyLegalMoves() {
        assertEquals(20, engine.legalMoves(ChessEngine.START_FEN).size());
        assertTrue(engine.legalMoves(ChessEngine.START_FEN).contains("e2e4"));
    }

    @Test
    void legalOpeningMovePassesTurnToBlack() {
        MoveResult r = engine.applyMove(ChessEngine.START_FEN, "e2", "e4", null);

        assertEquals("BLACK", r.sideToMove());
        assertEquals(GameStatus.IN_PROGRESS, r.status());
        assertFalse(r.check());
        assertNull(r.winner());
    }

    @Test
    void illegalMoveIsRejected() {
        // A pawn cannot jump three squares.
        assertThrows(IllegalMoveException.class,
                () -> engine.applyMove(ChessEngine.START_FEN, "e2", "e5", null));
    }

    @Test
    void cannotMoveTheOpponentsPieces() {
        // It is White's turn, so a Black pawn cannot move.
        assertThrows(IllegalMoveException.class,
                () -> engine.applyMove(ChessEngine.START_FEN, "e7", "e5", null));
    }

    @Test
    void garbageInputIsRejectedWithoutCrashing() {
        assertThrows(IllegalMoveException.class,
                () -> engine.applyMove(ChessEngine.START_FEN, "zz", null, "x"));
    }

    @Test
    void foolsMateEndsInCheckmateWonByBlack() {
        String[][] moves = {{"f2", "f3"}, {"e7", "e5"}, {"g2", "g4"}, {"d8", "h4"}};

        String fen = ChessEngine.START_FEN;
        MoveResult last = null;
        for (String[] m : moves) {
            last = engine.applyMove(fen, m[0], m[1], null);
            fen = last.fen();
        }

        assertEquals(GameStatus.CHECKMATE, last.status());
        assertEquals("BLACK", last.winner());
        assertTrue(last.check());
    }

    @Test
    void promotionRequiresChoosingAPiece() {
        // White pawn on a7 about to promote; Black king on a1, White king on h1.
        String fen = "8/P7/8/8/8/8/8/k6K w - - 0 1";

        assertThrows(IllegalMoveException.class,
                () -> engine.applyMove(fen, "a7", "a8", null));

        MoveResult r = engine.applyMove(fen, "a7", "a8", "Q");
        assertTrue(r.check()); // the new queen attacks the king along the a-file
    }
}
