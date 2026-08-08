CREATE TABLE password_verification_codes (
    id UUID PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    purpose VARCHAR(30) NOT NULL,
    code_hash VARCHAR(64) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_password_code_purpose CHECK (purpose IN ('PASSWORD_CHANGE', 'PASSWORD_RESET')),
    CONSTRAINT chk_password_code_attempts CHECK (attempts >= 0)
);

CREATE INDEX idx_password_codes_lookup
    ON password_verification_codes (user_id, purpose, created_at DESC);
CREATE INDEX idx_password_codes_expiry ON password_verification_codes (expires_at);
