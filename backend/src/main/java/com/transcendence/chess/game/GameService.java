package com.transcendence.chess.game;

import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.transcendence.chess.common.ConflictException;
import com.transcendence.chess.common.ForbiddenException;
import com.transcendence.chess.common.NotFoundException;
import com.transcendence.chess.game.engine.ChessEngine;
import com.transcendence.chess.game.engine.GameStatus;
import com.transcendence.chess.game.engine.MoveResult;
import com.transcendence.chess.user.UserRepository;

@Service
public class GameService {

    private final GameRepository games;
    private final MoveRepository moves;
    private final UserRepository users;
    private final ApplicationEventPublisher events;
    // The engine is stateless, so a single instance is enough.
    private final ChessEngine engine = new ChessEngine();

    public GameService(GameRepository games, MoveRepository moves,
                       UserRepository users, ApplicationEventPublisher events) {
        this.games = games;
        this.moves = moves;
        this.users = users;
        this.events = events;
    }

    @Transactional
    public GameResponse create(Long userId) {
        return toResponse(games.save(new Game(userId)));
    }

    @Transactional
    public GameResponse join(Long gameId, Long userId) {
        Game game = find(gameId);
        if (game.getBlackId() != null) {
            throw new ConflictException("The game already has two players");
        }
        if (game.getWhiteId().equals(userId)) {
            throw new ConflictException("You cannot join your own game");
        }
        game.join(userId); // saved automatically when the transaction commits

        GameResponse response = toResponse(game);
        events.publishEvent(new GameUpdatedEvent(response)); // delivered after commit
        return response;
    }

    @Transactional
    public GameResponse move(Long gameId, Long userId, MoveRequest request) {
        Game game = find(gameId);

        if (game.getBlackId() == null) {
            throw new ConflictException("Waiting for an opponent");
        }
        if (game.getStatus() != GameStatus.IN_PROGRESS) {
            throw new ConflictException("The game is over");
        }

        boolean isWhite = userId.equals(game.getWhiteId());
        boolean isBlack = userId.equals(game.getBlackId());
        if (!isWhite && !isBlack) {
            throw new ForbiddenException("You are not a player in this game");
        }

        boolean whitesTurn = engine.sideToMove(game.getFen()).equals("WHITE");
        if (whitesTurn != isWhite) {
            throw new ConflictException("It is not your turn");
        }

        String from = request.from().toLowerCase();
        String to = request.to().toLowerCase();
        String promotion = request.promotion() == null ? null : request.promotion().toUpperCase();

        // The engine throws IllegalMoveException if the move is not legal.
        MoveResult result = engine.applyMove(game.getFen(), from, to, promotion);

        int number = (int) moves.countByGameId(gameId) + 1;
        moves.save(new GameMove(gameId, number, from, to, promotion, result.fen()));
        game.applyMove(result);

        GameResponse response = toResponse(game);
        events.publishEvent(new GameUpdatedEvent(response)); // delivered after commit
        return response;
    }

    @Transactional(readOnly = true)
    public GameResponse get(Long gameId) {
        return toResponse(find(gameId));
    }

    @Transactional(readOnly = true)
    public List<GameResponse> openGames(Long userId) {
        return games.findByBlackIdIsNullAndWhiteIdNotOrderByCreatedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<GameResponse> myGames(Long userId) {
        return games.findByWhiteIdOrBlackIdOrderByCreatedAtDesc(userId, userId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<MoveResponse> movesOf(Long gameId) {
        find(gameId); // 404 if the game does not exist
        return moves.findByGameIdOrderByMoveNumberAsc(gameId)
                .stream().map(MoveResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<String> legalMoves(Long gameId) {
        return engine.legalMoves(find(gameId).getFen());
    }

    private Game find(Long gameId) {
        return games.findById(gameId)
                .orElseThrow(() -> new NotFoundException("Game not found"));
    }

    private GameResponse toResponse(Game g) {
        return new GameResponse(
                g.getId(), g.getWhiteId(), g.getBlackId(), g.getStatus(), g.getFen(),
                engine.sideToMove(g.getFen()), g.getWinnerId(), g.getBlackId() == null,
                nameOf(g.getWhiteId()), nameOf(g.getBlackId()));
    }

    // Returns the username, or null when there is no such player (yet).
    private String nameOf(Long userId) {
        if (userId == null) {
            return null;
        }
        return users.findById(userId).map(u -> u.getUsername()).orElse(null);
    }
}
