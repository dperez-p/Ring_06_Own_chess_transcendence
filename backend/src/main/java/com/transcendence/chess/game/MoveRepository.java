package com.transcendence.chess.game;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MoveRepository extends JpaRepository<GameMove, Long> {

    List<GameMove> findByGameIdOrderByMoveNumberAsc(Long gameId);

    long countByGameId(Long gameId);
}
