UPDATE channels
SET owner_email = LOWER(TRIM(owner_email))
WHERE owner_email IS NOT NULL;

ALTER TABLE channels
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMP(6);

ALTER TABLE channels
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP(6);

UPDATE channels
SET created_at = COALESCE(created_at, connected_at, CURRENT_TIMESTAMP),
    updated_at = COALESCE(updated_at, disconnected_at, connected_at, CURRENT_TIMESTAMP)
WHERE created_at IS NULL OR updated_at IS NULL;

ALTER TABLE channels
    ALTER COLUMN created_at SET NOT NULL;

ALTER TABLE channels
    ALTER COLUMN updated_at SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uk_channels_owner_platform_name
    ON channels (owner_email, platform, account_name);
