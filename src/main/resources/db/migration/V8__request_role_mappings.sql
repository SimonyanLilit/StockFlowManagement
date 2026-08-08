CREATE TABLE request_maps (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    path_pattern VARCHAR(255) NOT NULL,
    http_method VARCHAR(10),
    priority INTEGER NOT NULL DEFAULT 100,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_request_map_method CHECK (http_method IS NULL OR http_method IN ('GET','POST','PUT','PATCH','DELETE')),
    CONSTRAINT chk_request_map_path CHECK (path_pattern LIKE '/api/%')
);

CREATE TABLE request_map_roles (
    request_map_id BIGINT NOT NULL REFERENCES request_maps(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE RESTRICT,
    PRIMARY KEY (request_map_id, role_id)
);

CREATE INDEX idx_request_maps_evaluation ON request_maps (enabled, priority, id);

CREATE TABLE request_maps_aud (
    id BIGINT NOT NULL,
    rev INTEGER NOT NULL REFERENCES revinfo(rev),
    revtype SMALLINT,
    name VARCHAR(120),
    path_pattern VARCHAR(255),
    http_method VARCHAR(10),
    priority INTEGER,
    enabled BOOLEAN,
    created_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ,
    PRIMARY KEY (rev, id)
);

CREATE TABLE request_map_roles_aud (
    rev INTEGER NOT NULL REFERENCES revinfo(rev),
    request_map_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    revtype SMALLINT,
    PRIMARY KEY (rev, request_map_id, role_id)
);

INSERT INTO request_maps (name, path_pattern, http_method, priority) VALUES
    ('View inventory', '/api/v1/inventory/**', 'GET', 10),
    ('Create inventory data', '/api/v1/inventory/**', 'POST', 20),
    ('Update inventory data', '/api/v1/inventory/**', 'PUT', 30),
    ('Current user profile', '/api/v1/auth/me', 'GET', 40),
    ('Direct password change', '/api/v1/auth/change-password', 'POST', 41),
    ('Verified password change', '/api/v1/auth/password-change/**', 'POST', 42),
    ('Audit history', '/api/v1/audit/**', NULL, 50),
    ('Administration', '/api/v1/admin/**', NULL, 60);

INSERT INTO request_map_roles (request_map_id, role_id)
SELECT request_map.id, role.id FROM request_maps request_map CROSS JOIN roles role
WHERE request_map.name IN ('View inventory', 'Current user profile', 'Direct password change', 'Verified password change');

INSERT INTO request_map_roles (request_map_id, role_id)
SELECT request_map.id, role.id FROM request_maps request_map JOIN roles role ON role.name IN ('ADMIN','MANAGER','WAREHOUSE_EMPLOYEE')
WHERE request_map.name = 'Create inventory data';

INSERT INTO request_map_roles (request_map_id, role_id)
SELECT request_map.id, role.id FROM request_maps request_map JOIN roles role ON role.name IN ('ADMIN','MANAGER')
WHERE request_map.name = 'Update inventory data';

INSERT INTO request_map_roles (request_map_id, role_id)
SELECT request_map.id, role.id FROM request_maps request_map JOIN roles role ON role.name = 'ADMIN'
WHERE request_map.name IN ('Audit history', 'Administration');
