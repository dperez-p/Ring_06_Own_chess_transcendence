package com.transcendence.chess.auth.oauth;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.transcendence.chess.common.ConflictException;
import com.transcendence.chess.user.User;
import com.transcendence.chess.user.UserRepository;

@Service
public class OAuthService {

    private final UserRepository users;
    private final String baseUrl;
    private final RestClient http = RestClient.create();

    public OAuthService(UserRepository users, @Value("${app.oauth.base-url}") String baseUrl) {
        this.users = users;
        this.baseUrl = baseUrl;
    }

    // Must match, character by character, the redirect URI registered at the provider.
    public String redirectUri(OAuthProvider provider) {
        return baseUrl + "/api/auth/oauth/" + provider.name() + "/callback";
    }

    // Step 2 of the flow: the URL where we send the user to log in.
    public String authorizationUrl(OAuthProvider provider, String state) {
        return provider.authorizeUrl()
                + "?client_id=" + enc(provider.clientId())
                + "&redirect_uri=" + enc(redirectUri(provider))
                + "&response_type=code"
                + "&scope=" + enc(provider.scope())
                + "&state=" + enc(state);
    }

    // Steps 5-8: exchange the code for an access token, then ask who the user is.
    // Not @Transactional on purpose: we must not hold a DB connection while waiting
    // for an external server.
    public OAuthProfile fetchProfile(OAuthProvider provider, String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("redirect_uri", redirectUri(provider));
        form.add("client_id", provider.clientId());
        form.add("client_secret", provider.clientSecret()); // server-to-server only

        JsonNode tokenResponse = http.post()
                .uri(provider.tokenUrl())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(JsonNode.class);

        String accessToken = tokenResponse == null ? "" : tokenResponse.path("access_token").asText();
        if (accessToken.isBlank()) {
            throw new IllegalStateException("No access token in the provider response");
        }

        JsonNode json = http.get()
                .uri(provider.profileUrl())
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(JsonNode.class);
        if (json == null) {
            throw new IllegalStateException("Empty profile response");
        }

        OAuthProfile profile = provider.profileMapper().apply(json);
        if (profile.subject().isBlank() || profile.email().isBlank()) {
            throw new IllegalStateException("The provider did not return an id and an email");
        }
        return profile;
    }

    // Returns the existing account for this external identity, or creates it.
    @Transactional
    public User findOrCreateUser(OAuthProvider provider, OAuthProfile profile) {
        return users.findByOauthProviderAndOauthSubject(provider.name(), profile.subject())
                .orElseGet(() -> createUser(provider, profile));
    }

    private User createUser(OAuthProvider provider, OAuthProfile profile) {
        String email = profile.email().trim().toLowerCase();

        // Never link by email: without email verification on our side, an attacker could
        // pre-register the victim's email (account takeover).
        if (users.existsByEmail(email)) {
            throw new ConflictException("Email already registered with another login method");
        }
        String username = freeUsername(profile.suggestedUsername());
        return users.save(User.fromOAuth(email, username, provider.name(), profile.subject()));
    }

    // Usernames are unique: clean the suggestion and add a number until it is free.
    private String freeUsername(String suggested) {
        String base = suggested == null ? "" : suggested.toLowerCase().replaceAll("[^a-z0-9_]", "");
        if (base.length() < 3) {
            base = "player";
        }
        if (base.length() > 30) {
            base = base.substring(0, 30);
        }
        String candidate = base;
        for (int i = 2; users.existsByUsername(candidate); i++) {
            candidate = base + i;
        }
        return candidate;
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
