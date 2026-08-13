CREATE TABLE notifications (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  title VARCHAR(160) NOT NULL,
  message VARCHAR(1000) NOT NULL,
  type VARCHAR(40) NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_notifications_user_created ON notifications(user_id, created_at DESC);
CREATE INDEX idx_notifications_user_unread ON notifications(user_id, is_read) WHERE is_read = FALSE;

INSERT INTO request_maps(name,path_pattern,http_method,priority)
VALUES ('View notifications','/api/v1/notifications/**',NULL,94);
INSERT INTO request_map_roles(request_map_id,role_id)
SELECT rm.id,r.id FROM request_maps rm CROSS JOIN roles r WHERE rm.name='View notifications';
