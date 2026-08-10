ALTER TABLE stock_movements DROP CONSTRAINT stock_movements_movement_type_check;
ALTER TABLE stock_movements ADD CONSTRAINT stock_movements_movement_type_check
  CHECK (movement_type IN ('RECEIPT','ISSUE','ADJUSTMENT','PURCHASE_RECEIPT','SALE','TRANSFER_OUT','TRANSFER_IN'));

CREATE SEQUENCE warehouse_transfer_number_seq START WITH 1;
CREATE TABLE warehouse_transfers (
  id BIGSERIAL PRIMARY KEY,
  transfer_number VARCHAR(30) NOT NULL UNIQUE,
  source_warehouse_id BIGINT NOT NULL REFERENCES warehouses(id) ON DELETE RESTRICT,
  destination_warehouse_id BIGINT NOT NULL REFERENCES warehouses(id) ON DELETE RESTRICT,
  status VARCHAR(30) NOT NULL,
  notes VARCHAR(1000),
  created_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
  approved_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
  completed_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  completed_at TIMESTAMPTZ,
  CONSTRAINT chk_transfer_warehouses CHECK (source_warehouse_id <> destination_warehouse_id),
  CONSTRAINT chk_transfer_status CHECK (status IN ('DRAFT','SUBMITTED','APPROVED','COMPLETED','CANCELLED'))
);
CREATE TABLE warehouse_transfer_items (
  id BIGSERIAL PRIMARY KEY,
  warehouse_transfer_id BIGINT NOT NULL REFERENCES warehouse_transfers(id) ON DELETE CASCADE,
  product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
  quantity NUMERIC(19,3) NOT NULL CHECK (quantity > 0),
  UNIQUE (warehouse_transfer_id, product_id)
);
CREATE INDEX idx_transfers_status_created ON warehouse_transfers(status,created_at DESC);
CREATE INDEX idx_transfer_items_product ON warehouse_transfer_items(product_id);

CREATE TABLE warehouse_transfers_aud (
  id BIGINT NOT NULL, rev INTEGER NOT NULL REFERENCES revinfo(rev), revtype SMALLINT,
  transfer_number VARCHAR(30), source_warehouse_id BIGINT, destination_warehouse_id BIGINT,
  status VARCHAR(30), notes VARCHAR(1000), created_by BIGINT, approved_by BIGINT,
  completed_by BIGINT, created_at TIMESTAMPTZ, updated_at TIMESTAMPTZ, completed_at TIMESTAMPTZ,
  PRIMARY KEY (rev,id)
);
CREATE TABLE warehouse_transfer_items_aud (
  id BIGINT NOT NULL, rev INTEGER NOT NULL REFERENCES revinfo(rev), revtype SMALLINT,
  warehouse_transfer_id BIGINT, product_id BIGINT, quantity NUMERIC(19,3), PRIMARY KEY (rev,id)
);

INSERT INTO request_maps(name,path_pattern,http_method,priority) VALUES
  ('View transfers','/api/v1/transfers/**','GET',90),
  ('Create transfers','/api/v1/transfers/**','POST',91),
  ('Update transfers','/api/v1/transfers/**','PUT',92),
  ('View reports','/api/v1/reports/**','GET',93);
INSERT INTO request_map_roles(request_map_id,role_id)
  SELECT rm.id,r.id FROM request_maps rm CROSS JOIN roles r WHERE rm.name IN ('View transfers','View reports');
INSERT INTO request_map_roles(request_map_id,role_id)
  SELECT rm.id,r.id FROM request_maps rm JOIN roles r ON r.name IN ('ADMIN','MANAGER','WAREHOUSE_EMPLOYEE') WHERE rm.name='Create transfers';
INSERT INTO request_map_roles(request_map_id,role_id)
  SELECT rm.id,r.id FROM request_maps rm JOIN roles r ON r.name IN ('ADMIN','MANAGER') WHERE rm.name='Update transfers';
