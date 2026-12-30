package com.transcendence.chess.stats;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.transcendence.chess.game.Game;
import com.transcendence.chess.game.GameRepository;
import com.transcendence.chess.game.engine.GameStatus;

@Service
public class StatsService {

    private final GameRepository games;

    public StatsService(GameRepository games) {
        this.games = games;
    }

    // Stats are computed from the games table, so there is no second copy of the data.
    @Transactional(readOnly = true)
    public StatsResponse statsOf(Long userId) {
        int wins = 0;
        int losses = 0;
        int draws = 0;
        int inProgress = 0;

        for (Game g : games.findByWhiteIdOrBlackIdOrderByCreatedAtDesc(userId, userId)) {
            if (g.getStatus() == GameStatus.IN_PROGRESS) {
                inProgress++;
            } else if (g.getWinnerId() == null) {
                draws++;
            } else if (g.getWinnerId().equals(userId)) {
                wins++;
            } else {
                losses++;
            }
        }
        return new StatsResponse(wins + losses + draws, wins, losses, draws, inProgress);
    }
}
