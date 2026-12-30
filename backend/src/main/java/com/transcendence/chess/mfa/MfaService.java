package com.transcendence.chess.mfa;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.transcendence.chess.common.BadRequestException;
import com.transcendence.chess.common.ConflictException;
import com.transcendence.chess.common.UnauthorizedException;
import com.transcendence.chess.user.User;
import com.transcendence.chess.user.UserRepository;

@Service
public class MfaService {

    private static final String ISSUER = "ft_transcendence";
    private static final int RECOVERY_CODE_COUNT = 10;
    // No 0/O or 1/I: easier to copy by hand from a piece of paper.
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final RecoveryCodeRepository recoveryCodes;
    private final SecretCipher cipher;
    private final PasswordEncoder passwordEncoder;

    public MfaService(UserRepository users, RecoveryCodeRepository recoveryCodes,
                      SecretCipher cipher, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.recoveryCodes = recoveryCodes;
        this.cipher = cipher;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public boolean isEnabled(Long userId) {
        return find(userId).isTotpEnabled();
    }

    // Step 1: create a secret and keep it (encrypted), but do NOT turn 2FA on yet.
    @Transactional
    public MfaSetupResponse setup(Long userId) {
        User user = find(userId);
        if (user.getPasswordHash() == null) {
            // OAuth accounts are protected by Google / 42 themselves.
            throw new BadRequestException("Two-factor authentication is only available for accounts with a password");
        }
        if (user.isTotpEnabled()) {
            throw new ConflictException("Two-factor authentication is already enabled");
        }

        String secret = Totp.newSecret();
        user.storeTotpSecret(cipher.encrypt(secret));
        return new MfaSetupResponse(secret, Totp.uri(ISSUER, user.getEmail(), secret));
    }

    // Used by the 2FA login step. Accepts an authenticator code (6 digits) or a recovery code.
    @Transactional
    public boolean verifyLoginCode(Long userId, String code) {
        User user = find(userId);
        if (!user.isTotpEnabled() || user.getTotpSecretEnc() == null) {
            return false;
        }
        String normalized = code.trim();
        if (normalized.matches("\\d{6}")) {
            return Totp.verify(cipher.decrypt(user.getTotpSecretEnc()), normalized, Instant.now());
        }
        return useRecoveryCode(userId, normalized.toUpperCase());
    }

    // A recovery code works once: it is marked as used and never accepted again.
    private boolean useRecoveryCode(Long userId, String code) {
        for (RecoveryCode stored : recoveryCodes.findByUserIdAndUsedAtIsNull(userId)) {
            if (passwordEncoder.matches(code, stored.getCodeHash())) {
                stored.markUsed();
                return true;
            }
        }
        return false;
    }

    // Step 2: the user proves the authenticator app has the secret. Only now 2FA is on.
    // Returns the recovery codes in clear text: this is the only time they are shown.
    @Transactional
    public List<String> enable(Long userId, String code) {
        User user = find(userId);
        if (user.isTotpEnabled()) {
            throw new ConflictException("Two-factor authentication is already enabled");
        }
        if (user.getTotpSecretEnc() == null) {
            throw new BadRequestException("Start the setup first");
        }
        if (!Totp.verify(cipher.decrypt(user.getTotpSecretEnc()), code, Instant.now())) {
            throw new BadRequestException("Invalid code");
        }

        user.enableTotp();
        return createRecoveryCodes(userId);
    }

    // Turning it off needs BOTH the password and a current code, so somebody who finds
    // an open session on a computer cannot just switch the protection off.
    @Transactional
    public void disable(Long userId, String password, String code) {
        User user = find(userId);
        if (!user.isTotpEnabled()) {
            throw new BadRequestException("Two-factor authentication is not enabled");
        }
        boolean passwordOk = user.getPasswordHash() != null
                && passwordEncoder.matches(password, user.getPasswordHash());
        boolean codeOk = Totp.verify(cipher.decrypt(user.getTotpSecretEnc()), code, Instant.now());

        // One message for both failures: do not tell which one was wrong.
        if (!passwordOk || !codeOk) {
            throw new BadRequestException("Invalid password or code");
        }

        user.disableTotp();
        recoveryCodes.deleteByUserId(userId);
    }

    private List<String> createRecoveryCodes(Long userId) {
        recoveryCodes.deleteByUserId(userId); // replace any older set
        List<String> plain = new ArrayList<>();
        for (int i = 0; i < RECOVERY_CODE_COUNT; i++) {
            String code = randomCode();
            plain.add(code);
            recoveryCodes.save(new RecoveryCode(userId, passwordEncoder.encode(code)));
        }
        return plain;
    }

    // Format XXXXX-XXXXX (10 symbols out of 32: 50 bits).
    private static String randomCode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            if (i == 5) {
                sb.append('-');
            }
            sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }

    private User find(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User no longer exists"));
    }
}
