package com.transcendence.chess.game;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GameRepository extends JpaRepository<Game, Long> {

    // Games waiting for an opponent that were not created by this user.
    List<Game> findByBlackIdIsNullAndWhiteIdNotOrderByCreatedAtDesc(Long userId);

    // Games where the user plays as White or as Black.
    List<Game> findByWhiteIdOrBlackIdOrderByCreatedAtDesc(Long whiteId, Long blackId);
}
