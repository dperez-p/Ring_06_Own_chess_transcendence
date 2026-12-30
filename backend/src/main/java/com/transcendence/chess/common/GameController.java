package com.transcendence.chess.game;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameService service;

    public GameController(GameService service) {
        this.service = service;
    }

    // The user id comes from the JWT (set by JwtAuthFilter), never from the request body.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GameResponse create(@AuthenticationPrincipal Long userId) {
        return service.create(userId);
    }

    @GetMapping("/open")
    public List<GameResponse> open(@AuthenticationPrincipal Long userId) {
        return service.openGames(userId);
    }

    @GetMapping("/mine")
    public List<GameResponse> mine(@AuthenticationPrincipal Long userId) {
        return service.myGames(userId);
    }

    @GetMapping("/{id}")
    public GameResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/{id}/join")
    public GameResponse join(@PathVariable Long id, @AuthenticationPrincipal Long userId) {
        return service.join(id, userId);
    }

    @GetMapping("/{id}/moves")
    public List<MoveResponse> moves(@PathVariable Long id) {
        return service.movesOf(id);
    }

    @GetMapping("/{id}/legal-moves")
    public List<String> legalMoves(@PathVariable Long id) {
        return service.legalMoves(id);
    }

    @PostMapping("/{id}/moves")
    public GameResponse move(@PathVariable Long id,
                             @AuthenticationPrincipal Long userId,
                             @Valid @RequestBody MoveRequest request) {
        return service.move(id, userId, request);
    }
}
