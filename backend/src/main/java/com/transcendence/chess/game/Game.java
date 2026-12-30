package com.transcendence.chess.game;

import java.time.Instant;

import com.transcendence.chess.game.engine.ChessEngine;
import com.transcendence.chess.game.engine.GameStatus;
import com.transcendence.chess.game.engine.MoveResult;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "games")
public class Game {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "white_id", nullable = false)
    private Long whiteId;

    @Column(name = "black_id")
    private Long blackId;

    // Stored as text ("IN_PROGRESS", "CHECKMATE"...), not as a number.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GameStatus status;

    @Column(nullable = false)
    private String fen;

    @Column(name = "winner_id")
    private Long winnerId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "ended_at")
    private Instant endedAt;

    // Optimistic locking: Hibernate adds "AND version = ?" to every UPDATE and bumps it.
    @Version
    private Long version;

    protected Game() {}

    public Game(Long whiteId) {
        this.whiteId = whiteId;
        this.status = GameStatus.IN_PROGRESS;
        this.fen = ChessEngine.START_FEN;
    }

    public void join(Long playerId) {
        this.blackId = playerId;
    }

    // Applies the outcome of a valid move to the game.
    public void applyMove(MoveResult result) {
        this.fen = result.fen();
        this.status = result.status();
        if (result.status() != GameStatus.IN_PROGRESS) {
            this.endedAt = Instant.now();
            if ("WHITE".equals(result.winner())) {
                this.winnerId = whiteId;
            } else if ("BLACK".equals(result.winner())) {
                this.winnerId = blackId;
            }
        }
    }

    public Long getId() { return id; }
    public Long getWhiteId() { return whiteId; }
    public Long getBlackId() { return blackId; }
    public GameStatus getStatus() { return status; }
    public String getFen() { return fen; }
    public Long getWinnerId() { return winnerId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getEndedAt() { return endedAt; }
}
