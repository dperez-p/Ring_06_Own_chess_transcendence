package com.transcendence.chess.game.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.Side;
import com.github.bhlangonijr.chesslib.move.Move;

// Pure chess logic: no Spring, no database. It receives a position (FEN) and a
// proposed move, and answers with the new position or rejects the move.
public class ChessEngine {

    public static final String START_FEN =
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    // from/to are squares like "e2" and "e4". promotion is "Q", "R", "B", "N" or null.
    public MoveResult applyMove(String fen, String from, String to, String promotion) {
        Board board = loadBoard(fen);
        Side mover = board.getSideToMove();

        Move move = findLegalMove(board, from, to, promotion);
        board.doMove(move);

        GameStatus status = statusOf(board);
        String winner = status == GameStatus.CHECKMATE ? mover.name() : null;
        return new MoveResult(
                board.getFen(),
                status,
                board.getSideToMove().name(),
                board.isKingAttacked(),
                winner);
    }

    // All legal moves in the position as "e2e4" (or "a7a8q" for promotions).
    // The UI will use this later to highlight where a piece can go.
    public List<String> legalMoves(String fen) {
        Board board = loadBoard(fen);
        List<String> result = new ArrayList<>();
        for (Move m : board.legalMoves()) {
            result.add(describe(m));
        }
        return result;
    }

        // "WHITE" or "BLACK": whose turn it is in the given position.
    public String sideToMove(String fen) {
        return loadBoard(fen).getSideToMove().name();
    }

    private Board loadBoard(String fen) {
        Board board = new Board();
        board.loadFromFen(fen);
        return board;
    }

    // We never trust the client: the move must be one of the legal moves the library
    // computes. Comparing strings also means garbage input simply matches nothing.
    private Move findLegalMove(Board board, String from, String to, String promotion) {
        String wantedFrom = normalize(from);
        String wantedTo = normalize(to);
        String wantedPromotion = normalize(promotion);

        for (Move m : board.legalMoves()) {
            if (m.getFrom().name().equals(wantedFrom)
                    && m.getTo().name().equals(wantedTo)
                    && promotionLetter(m.getPromotion()).equals(wantedPromotion)) {
                return m;
            }
        }
        throw new IllegalMoveException("Illegal move: " + from + " -> " + to);
    }

    private GameStatus statusOf(Board board) {
        if (board.isMated()) {
            return GameStatus.CHECKMATE;
        }
        if (board.isStaleMate()) {
            return GameStatus.STALEMATE;
        }
        if (board.isDraw()) {
            return GameStatus.DRAW;
        }
        return GameStatus.IN_PROGRESS;
    }

    private String describe(Move m) {
        return (m.getFrom().name() + m.getTo().name() + promotionLetter(m.getPromotion()))
                .toLowerCase(Locale.ROOT);
    }

    private String promotionLetter(Piece piece) {
        if (piece == null || piece == Piece.NONE) {
            return "";
        }
        return switch (piece.getPieceType()) {
            case QUEEN -> "Q";
            case ROOK -> "R";
            case BISHOP -> "B";
            case KNIGHT -> "N";
            default -> "";
        };
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }
}
