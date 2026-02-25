CREATE TABLE token_blacklist (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    user_id UUID,
    blacklisted_at TIMESTAMP NOT NULL DEFAULT NOW(),
    reason VARCHAR(255)
);

CREATE INDEX idx_blacklist_token_hash ON token_blacklist(token_hash);
CREATE INDEX idx_blacklist_expires ON token_blacklist(expires_at);
