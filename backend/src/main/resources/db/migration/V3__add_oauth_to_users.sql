-- OAuth users have no local password.
ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;

-- Which provider the account came from ('google', '42') and the user's id there.
ALTER TABLE users ADD COLUMN oauth_provider VARCHAR(20);
ALTER TABLE users ADD COLUMN oauth_subject  VARCHAR(100);

-- The same external account can only exist once.
-- Note: NULLs are not equal in a UNIQUE constraint, so local users (both NULL) never clash.
ALTER TABLE users ADD CONSTRAINT users_oauth_unique UNIQUE (oauth_provider, oauth_subject);

-- Every account must have some way to log in: a password or an OAuth identity.
ALTER TABLE users ADD CONSTRAINT users_has_credentials
    CHECK (password_hash IS NOT NULL OR oauth_provider IS NOT NULL);
