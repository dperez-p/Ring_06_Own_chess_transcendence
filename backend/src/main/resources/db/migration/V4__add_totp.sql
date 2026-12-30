-- The TOTP secret, encrypted by the application (AES-GCM). Never stored in clear text.
ALTER TABLE users ADD COLUMN totp_secret_enc VARCHAR(255);

-- 2FA is only "on" after the user confirmed a valid code.
ALTER TABLE users ADD COLUMN totp_enabled BOOLEAN NOT NULL DEFAULT FALSE;

-- An enabled 2FA must have a secret.
ALTER TABLE users ADD CONSTRAINT users_totp_has_secret
    CHECK (NOT totp_enabled OR totp_secret_enc IS NOT NULL);

-- One-time recovery codes. Only a hash is stored, like a password.
CREATE TABLE recovery_codes (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    code_hash  VARCHAR(255) NOT NULL,
    used_at    TIMESTAMPTZ
);

CREATE INDEX idx_recovery_codes_user ON recovery_codes (user_id);
