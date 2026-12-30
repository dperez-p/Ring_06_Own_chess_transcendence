package com.transcendence.chess.game;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "moves")
public class GameMove {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_id", nullable = false)
    private Long gameId;

    @Column(name = "move_number", nullable = false)
    private int moveNumber;

    @Column(name = "from_square", nullable = false)
    private String fromSquare;

    @Column(name = "to_square", nullable = false)
    private String toSquare;

    private String promotion;

    @Column(name = "fen_after", nullable = false)
    private String fenAfter;

    @Column(name = "played_at", nullable = false)
    private Instant playedAt = Instant.now();

    protected GameMove() {}

    public GameMove(Long gameId, int moveNumber, String fromSquare, String toSquare,
                    String promotion, String fenAfter) {
        this.gameId = gameId;
        this.moveNumber = moveNumber;
        this.fromSquare = fromSquare;
        this.toSquare = toSquare;
        this.promotion = promotion;
        this.fenAfter = fenAfter;
    }

    public int getMoveNumber() { return moveNumber; }
    public String getFromSquare() { return fromSquare; }
    public String getToSquare() { return toSquare; }
    public String getPromotion() { return promotion; }
    public String getFenAfter() { return fenAfter; }
}
