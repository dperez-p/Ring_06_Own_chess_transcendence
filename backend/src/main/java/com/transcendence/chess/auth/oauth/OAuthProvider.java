package com.transcendence.chess.auth.oauth;

import java.util.function.Function;

import com.fasterxml.jackson.databind.JsonNode;

// Everything that differs between providers lives here; the flow itself is shared.
public record OAuthProvider(
        String name,            // used in our URLs: "google", "42"
        String authorizeUrl,    // where the user is sent to log in
        String tokenUrl,        // where we exchange the code for an access token
        String profileUrl,      // where we ask who the user is
        String scope,
        String clientId,
        String clientSecret,
        Function<JsonNode, OAuthProfile> profileMapper  // provider JSON -> our OAuthProfile
) {
    // A provider with empty credentials in .env is simply disabled.
    public boolean isConfigured() {
        return clientId != null && !clientId.isBlank()
                && clientSecret != null && !clientSecret.isBlank();
    }
}
