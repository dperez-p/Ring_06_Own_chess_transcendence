package com.transcendence.chess.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Counts failed attempts per key (an email, a user id...) in a time window and blocks the key
// after too many. In memory: it is reset when the backend restarts, and it is not shared
// between several backend instances. Enough for this project; a real deployment with
// several instances would keep the counters in Redis or the database.
@Component
public class AttemptLimiter {

    // The first failure starts the window; the counter is forgotten when the window ends.
    private record Window(int failures, Instant start) {}

    private static final int MAX_TRACKED_KEYS = 10_000;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final int maxFailures;
    private final Duration window;

    public AttemptLimiter(@Value("${app.security.max-failed-attempts:5}") int maxFailures,
                          @Value("${app.security.attempt-window-minutes:15}") long windowMinutes) {
        this.maxFailures = maxFailures;
        this.window = Duration.ofMinutes(windowMinutes);
    }

    public boolean isBlocked(String key) {
        Window w = windows.get(key);
        return w != null && !expired(w) && w.failures() >= maxFailures;
    }

    public void recordFailure(String key) {
        // Do not let an attacker fill the memory with endless different keys.
        if (windows.size() > MAX_TRACKED_KEYS) {
            windows.values().removeIf(this::expired);
        }
        // merge() is atomic: two simultaneous failures are both counted.
        windows.merge(key, new Window(1, now()),
                (old, fresh) -> expired(old) ? fresh : new Window(old.failures() + 1, old.start()));
    }

    public void reset(String key) {
        windows.remove(key);
    }

    // Overridable so that a test can move the clock.
    protected Instant now() {
        return Instant.now();
    }

    private boolean expired(Window w) {
        return w.start().plus(window).isBefore(now());
    }
}
