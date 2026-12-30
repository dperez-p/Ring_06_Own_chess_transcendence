package com.transcendence.chess.mfa;

// "otpauthUri" is what the frontend turns into a QR code.
// "secret" is shown as text too, for people who cannot scan.
public record MfaSetupResponse(String secret, String otpauthUri) {}
