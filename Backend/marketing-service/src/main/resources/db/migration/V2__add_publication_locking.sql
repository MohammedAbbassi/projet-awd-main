ALTER TABLE scheduled_posts
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_scheduled_posts_status_last_attempt
    ON scheduled_posts (status, last_attempt_at);
