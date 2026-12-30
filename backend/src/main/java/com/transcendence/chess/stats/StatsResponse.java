package com.transcendence.chess.stats;

public record StatsResponse(
        int played,
        int wins,
        int losses,
        int draws,
        int inProgress
) {}
