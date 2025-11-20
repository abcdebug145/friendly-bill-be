ALTER TABLE users
    ADD COLUMN IF NOT EXISTS username VARCHAR(100);

UPDATE users
SET username = CONCAT(
        SPLIT_PART(email, '@', 1),
        '_',
        SUBSTRING(REPLACE(id::text, '-', '') FROM 1 FOR 6)
    )
WHERE username IS NULL OR TRIM(username) = '';

ALTER TABLE users
    ALTER COLUMN username SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_users_username ON users (LOWER(username));
CREATE INDEX IF NOT EXISTS idx_users_email_lower ON users (LOWER(email));
CREATE INDEX IF NOT EXISTS idx_users_username_lower ON users (LOWER(username));
