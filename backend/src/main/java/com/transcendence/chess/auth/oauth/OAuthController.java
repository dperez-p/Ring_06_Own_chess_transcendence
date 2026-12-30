package com.transcendence.chess.auth.oauth;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.transcendence.chess.auth.JwtService;
import com.transcendence.chess.common.ConflictException;
import com.transcendence.chess.user.User;

@RestController
@RequestMapping("/api/auth/oauth")
public class OAuthController {

    private static final Logger log = LoggerFactory.getLogger(OAuthController.class);
    private static final String STATE_COOKIE = "oauth_state";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OAuthProviders providers;
    private final OAuthService service;
    private final JwtService jwtService;
    private final String baseUrl;

    public OAuthController(OAuthProviders providers, OAuthService service, JwtService jwtService,
                           @Value("${app.oauth.base-url}") String baseUrl) {
        this.providers = providers;
        this.service = service;
        this.jwtService = jwtService;
        this.baseUrl = baseUrl;
    }

    // Step 1-2: the "Sign in with ..." button points here. We create a random state,
    // remember it in a short-lived cookie and send the browser to the provider.
    @GetMapping("/{provider}/login")
    public ResponseEntity<Void> login(@PathVariable String provider) {
        Optional<OAuthProvider> found = providers.find(provider);
        if (found.isEmpty()) {
            return backToFrontend("error=provider_unavailable");
        }

        String state = newState();
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.SET_COOKIE, stateCookie(state, Duration.ofMinutes(5)).toString())
                .location(URI.create(service.authorizationUrl(found.get(), state)))
                .build();
    }

    // Step 4-9: the provider sends the user back here with ?code=...&state=...
    @GetMapping("/{provider}/callback")
    public ResponseEntity<Void> callback(
            @PathVariable String provider,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error,
            @CookieValue(name = STATE_COOKIE, required = false) String expectedState) {

        Optional<OAuthProvider> found = providers.find(provider);
        if (found.isEmpty()) {
            return backToFrontend("error=provider_unavailable");
        }
        // The user pressed "cancel" at the provider, or the request is incomplete.
        if (error != null || code == null) {
            return backToFrontend("error=access_denied");
        }
        // CSRF protection: the state must be the one WE created for THIS browser.
        if (!sameValue(state, expectedState)) {
            return backToFrontend("error=invalid_state");
        }

        try {
            OAuthProfile profile = service.fetchProfile(found.get(), code);
            User user = service.findOrCreateUser(found.get(), profile);
            // From here on it is a normal login: we hand out OUR token.
            return backToFrontend("token=" + jwtService.generateToken(user));
        } catch (ConflictException e) {
            return backToFrontend("error=email_in_use");
        } catch (RuntimeException e) {
            log.warn("OAuth login failed for provider {}: {}", provider, e.getMessage());
            return backToFrontend("error=oauth_failed");
        }
    }

    // Redirects to the Angular callback page. The data goes after "#" (the fragment):
    // browsers never send the fragment to a server, so the token stays out of the logs.
    // It also removes the state cookie, which is single use.
    private ResponseEntity<Void> backToFrontend(String fragment) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.SET_COOKIE, stateCookie("", Duration.ZERO).toString())
                .location(URI.create(baseUrl + "/oauth/callback#" + fragment))
                .build();
    }

    private static ResponseCookie stateCookie(String value, Duration maxAge) {
        return ResponseCookie.from(STATE_COOKIE, value)
                .httpOnly(true)          // JavaScript cannot read it
                .secure(true)            // only over HTTPS
                .sameSite("Lax")         // sent when the provider redirects the browser back to us
                .path("/api/auth/oauth") // only for these endpoints
                .maxAge(maxAge)
                .build();
    }

    private static String newState() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // Constant-time comparison: it does not leak how many characters matched.
    private static boolean sameValue(String a, String b) {
        if (a == null || b == null || a.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
