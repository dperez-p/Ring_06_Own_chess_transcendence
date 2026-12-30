package com.transcendence.chess.auth.oauth;

import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;

// Registry of the supported providers.
@Component
public class OAuthProviders {

    private final Map<String, OAuthProvider> providers;

    public OAuthProviders(
            @Value("${app.oauth.google.client-id}") String googleId,
            @Value("${app.oauth.google.client-secret}") String googleSecret,
            @Value("${app.oauth.ft.client-id}") String ftId,
            @Value("${app.oauth.ft.client-secret}") String ftSecret) {

        OAuthProvider google = new OAuthProvider(
                "google",
                "https://accounts.google.com/o/oauth2/v2/auth",
                "https://oauth2.googleapis.com/token",
                "https://openidconnect.googleapis.com/v1/userinfo",
                "openid email profile",
                googleId, googleSecret,
                OAuthProviders::mapGoogle);

        OAuthProvider ft = new OAuthProvider(
                "42",
                "https://api.intra.42.fr/oauth/authorize",
                "https://api.intra.42.fr/oauth/token",
                "https://api.intra.42.fr/v2/me",
                "public",
                ftId, ftSecret,
                OAuthProviders::mapFortyTwo);

        this.providers = Map.of(google.name(), google, ft.name(), ft);
    }

    // Empty when the provider does not exist or has no credentials configured.
    public Optional<OAuthProvider> find(String name) {
        return Optional.ofNullable(providers.get(name)).filter(OAuthProvider::isConfigured);
    }

    private static OAuthProfile mapGoogle(JsonNode json) {
        // Never trust an email the provider has not verified.
        if (!json.path("email_verified").asBoolean(false)) {
            throw new IllegalStateException("Google email is not verified");
        }
        return new OAuthProfile(
                json.path("sub").asText(),
                json.path("email").asText(),
                json.path("name").asText());
    }

    private static OAuthProfile mapFortyTwo(JsonNode json) {
        return new OAuthProfile(
                json.path("id").asText(),
                json.path("email").asText(),
                json.path("login").asText());
    }
}
