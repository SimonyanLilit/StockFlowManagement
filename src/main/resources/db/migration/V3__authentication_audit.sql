CREATE TABLE authentication_audit (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    email VARCHAR(255),
    event_type VARCHAR(40) NOT NULL,
    successful BOOLEAN NOT NULL,
    ip_address VARCHAR(45),
    user_agent VARCHAR(500),
    details VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_authentication_audit_created_at ON authentication_audit(created_at DESC);
CREATE INDEX idx_authentication_audit_user_id ON authentication_audit(user_id);
CREATE INDEX idx_authentication_audit_successful ON authentication_audit(successful);
