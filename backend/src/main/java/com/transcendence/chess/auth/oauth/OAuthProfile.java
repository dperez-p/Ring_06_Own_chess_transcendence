package com.transcendence.chess.auth.oauth;

// The only data we need from any provider, in one common shape.
public record OAuthProfile(String subject, String email, String suggestedUsername) {}
