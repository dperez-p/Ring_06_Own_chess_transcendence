package com.transcendence.chess.game;

// Published by the service when a game changes.
public record GameUpdatedEvent(GameResponse game) {}
