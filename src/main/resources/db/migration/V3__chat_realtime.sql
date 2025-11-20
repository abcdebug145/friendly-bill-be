-- Chat: soft-edit timestamp + read cursor per membership
ALTER TABLE messages
    ADD COLUMN IF NOT EXISTS edited_at TIMESTAMP WITH TIME ZONE NULL;

ALTER TABLE group_members
    ADD COLUMN IF NOT EXISTS last_read_message_id UUID NULL REFERENCES messages (id) ON DELETE SET NULL,
    ADD COLUMN IF NOT EXISTS last_read_at TIMESTAMP WITH TIME ZONE NULL;

CREATE INDEX IF NOT EXISTS idx_messages_group_created ON messages (group_id, created_at DESC);
