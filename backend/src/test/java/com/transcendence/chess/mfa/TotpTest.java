package com.transcendence.chess.mfa;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class TotpTest {

    // RFC 6238, Appendix B: the secret is the ASCII text "12345678901234567890".
    private static final byte[] RFC_KEY = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);
    private static final String RFC_SECRET = Totp.base32Encode(RFC_KEY);

    @Test
    void matchesTheRfc6238TestVectors() {
        long[] times = {59L, 1111111109L, 1111111111L, 1234567890L, 2000000000L, 20000000000L};
        int[] expected = {94287082, 7081804, 14050471, 89005924, 69279037, 65353130};

        for (int i = 0; i < times.length; i++) {
            // The RFC table uses 8 digits.
            assertEquals(expected[i], Totp.hotp(RFC_KEY, times[i] / 30, 8), "time " + times[i]);
        }
    }

    @Test
    void base32MatchesRfc4648() {
        assertEquals("MZXW6YTBOI", Totp.base32Encode("foobar".getBytes(StandardCharsets.US_ASCII)));
        assertArrayEquals("foobar".getBytes(StandardCharsets.US_ASCII), Totp.base32Decode("MZXW6YTBOI"));
    }

    @Test
    void acceptsTheCurrentAndNeighbourSteps() {
        // At time 59 the 6-digit code is 287082.
        assertTrue(Totp.verify(RFC_SECRET, "287082", Instant.ofEpochSecond(59)));
        assertTrue(Totp.verify(RFC_SECRET, "287082", Instant.ofEpochSecond(59 + 30)));   // phone one step behind
        assertTrue(Totp.verify(RFC_SECRET, "287082", Instant.ofEpochSecond(29)));        // phone one step ahead
    }

    @Test
    void rejectsOldWrongAndMalformedCodes() {
        assertFalse(Totp.verify(RFC_SECRET, "287082", Instant.ofEpochSecond(59 + 90)));  // too old
        assertFalse(Totp.verify(RFC_SECRET, "000000", Instant.ofEpochSecond(59)));
        assertFalse(Totp.verify(RFC_SECRET, "28708a", Instant.ofEpochSecond(59)));
        assertFalse(Totp.verify(RFC_SECRET, "2870", Instant.ofEpochSecond(59)));
        assertFalse(Totp.verify(RFC_SECRET, null, Instant.ofEpochSecond(59)));
    }

    @Test
    void keepsLeadingZeros() {
        // The RFC value 07081804 gives the 6-digit code 081804.
        assertTrue(Totp.verify(RFC_SECRET, "081804", Instant.ofEpochSecond(1111111109L)));
    }

    @Test
    void generatesDifferentValidLookingSecrets() {
        String a = Totp.newSecret();
        assertEquals(32, a.length());
        assertTrue(a.matches("[A-Z2-7]+"));
        assertNotEquals(a, Totp.newSecret());
    }
}
