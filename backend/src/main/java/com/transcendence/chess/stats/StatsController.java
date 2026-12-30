package com.transcendence.chess.stats;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService service;

    public StatsController(StatsService service) {
        this.service = service;
    }

    // The user id comes from the JWT, so nobody can read someone else's stats by changing a URL.
    @GetMapping("/me")
    public StatsResponse me(@AuthenticationPrincipal Long userId) {
        return service.statsOf(userId);
    }
}
