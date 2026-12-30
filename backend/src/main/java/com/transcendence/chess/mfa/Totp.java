package com.transcendence.chess.mfa;

import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

// Time-based one-time passwords (RFC 6238), built on top of HOTP (RFC 4226).
// Stateless: every method receives what it needs, so it is easy to test.
public final class Totp {

    private static final int STEP_SECONDS = 30;
    private static final int DIGITS = 6;
    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final SecureRandom RANDOM = new SecureRandom();

    private Totp() {}

    // A new random secret: 20 bytes (160 bits), written in Base32 so people and apps can type it.
    public static String newSecret() {
        byte[] bytes = new byte[20];
        RANDOM.nextBytes(bytes);
        return base32Encode(bytes);
    }

    // Accepts the code of the current 30-second step and of the previous and next ones,
    // because the clocks of the server and the phone are never exactly equal.
    public static boolean verify(String secretBase32, String code, Instant now) {
        if (code == null || !code.matches("\\d{6}")) {
            return false;
        }
        byte[] key = base32Decode(secretBase32);
        long step = now.getEpochSecond() / STEP_SECONDS;

        boolean valid = false;
        for (long s = step - 1; s <= step + 1; s++) {
            String expected = String.format("%0" + DIGITS + "d", hotp(key, s, DIGITS));
            // No early exit and a constant-time comparison: do not leak which step matched.
            valid |= MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8), code.getBytes(StandardCharsets.UTF_8));
        }
        return valid;
    }

    // The text inside the QR code. Authenticator apps read this format.
    public static String uri(String issuer, String account, String secretBase32) {
        return "otpauth://totp/" + label(issuer) + ":" + label(account)
                + "?secret=" + secretBase32
                + "&issuer=" + label(issuer)
                + "&algorithm=SHA1&digits=" + DIGITS + "&period=" + STEP_SECONDS;
    }

    // HOTP: HMAC-SHA1 of the counter, then "dynamic truncation" to a few decimal digits.
    static int hotp(byte[] key, long counter, int digits) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(counter).array());

            // The last 4 bits of the hash say where to read 4 bytes from.
            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ((hash[offset] & 0x7f) << 24)
                    | ((hash[offset + 1] & 0xff) << 16)
                    | ((hash[offset + 2] & 0xff) << 8)
                    | (hash[offset + 3] & 0xff);

            int modulo = 1;
            for (int i = 0; i < digits; i++) {
                modulo *= 10;
            }
            return binary % modulo;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA1 is not available", e);
        }
    }

    static String base32Encode(byte[] data) {
        StringBuilder out = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xff);
            bits += 8;
            while (bits >= 5) {
                out.append(BASE32.charAt((buffer >> (bits - 5)) & 31));
                bits -= 5;
            }
        }
        if (bits > 0) {
            out.append(BASE32.charAt((buffer << (5 - bits)) & 31));
        }
        return out.toString(); // no "=" padding: authenticator apps do not need it
    }

    static byte[] base32Decode(String text) {
        String clean = text.replace("=", "").replace(" ", "").toUpperCase(Locale.ROOT);
        ByteBuffer out = ByteBuffer.allocate(clean.length() * 5 / 8 + 1);
        int buffer = 0;
        int bits = 0;
        for (char c : clean.toCharArray()) {
            int value = BASE32.indexOf(c);
            if (value < 0) {
                throw new IllegalArgumentException("Invalid Base32 character: " + c);
            }
            buffer = (buffer << 5) | value;
            bits += 5;
            if (bits >= 8) {
                out.put((byte) ((buffer >> (bits - 8)) & 0xff));
                bits -= 8;
            }
        }
        byte[] result = new byte[out.position()];
        out.flip();
        out.get(result);
        return result;
    }

    // URL-encode, but a space must be %20 (not "+") inside an otpauth label.
    private static String label(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
