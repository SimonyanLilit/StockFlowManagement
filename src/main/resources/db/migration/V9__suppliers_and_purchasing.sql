ALTER TABLE stock_levels ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE stock_levels_aud ADD COLUMN version BIGINT;
ALTER TABLE stock_movements DROP CONSTRAINT stock_movements_movement_type_check;
ALTER TABLE stock_movements ADD CONSTRAINT stock_movements_movement_type_check CHECK (movement_type IN ('RECEIPT','ISSUE','ADJUSTMENT','PURCHASE_RECEIPT'));

CREATE TABLE suppliers (
    id BIGSERIAL PRIMARY KEY,
    company_name VARCHAR(180) NOT NULL UNIQUE,
    contact_name VARCHAR(180),
    email VARCHAR(255),
    phone VARCHAR(50),
    address VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE SEQUENCE purchase_order_number_seq START WITH 1;
CREATE TABLE purchase_orders (
    id BIGSERIAL PRIMARY KEY,
    order_number VARCHAR(30) NOT NULL UNIQUE,
    supplier_id BIGINT NOT NULL REFERENCES suppliers(id) ON DELETE RESTRICT,
    warehouse_id BIGINT NOT NULL REFERENCES warehouses(id) ON DELETE RESTRICT,
    status VARCHAR(30) NOT NULL,
    order_date DATE NOT NULL,
    expected_date DATE,
    total_amount NUMERIC(19,2) NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
    notes VARCHAR(1000),
    created_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    approved_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_purchase_order_status CHECK (status IN ('DRAFT','SUBMITTED','APPROVED','PARTIALLY_RECEIVED','RECEIVED','CANCELLED'))
);

CREATE TABLE purchase_order_items (
    id BIGSERIAL PRIMARY KEY,
    purchase_order_id BIGINT NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    quantity NUMERIC(19,3) NOT NULL CHECK (quantity > 0),
    received_quantity NUMERIC(19,3) NOT NULL DEFAULT 0 CHECK (received_quantity >= 0 AND received_quantity <= quantity),
    unit_cost NUMERIC(19,2) NOT NULL CHECK (unit_cost >= 0),
    line_total NUMERIC(19,2) NOT NULL CHECK (line_total >= 0),
    UNIQUE(purchase_order_id, product_id)
);

CREATE INDEX idx_suppliers_active_name ON suppliers(active, company_name);
CREATE INDEX idx_purchase_orders_status_date ON purchase_orders(status, order_date DESC);
CREATE INDEX idx_purchase_orders_supplier ON purchase_orders(supplier_id);

CREATE TABLE suppliers_aud (id BIGINT NOT NULL, rev INTEGER NOT NULL REFERENCES revinfo(rev), revtype SMALLINT, company_name VARCHAR(180), contact_name VARCHAR(180), email VARCHAR(255), phone VARCHAR(50), address VARCHAR(500), active BOOLEAN, created_at TIMESTAMPTZ, updated_at TIMESTAMPTZ, PRIMARY KEY(rev,id));
CREATE TABLE purchase_orders_aud (id BIGINT NOT NULL, rev INTEGER NOT NULL REFERENCES revinfo(rev), revtype SMALLINT, order_number VARCHAR(30), supplier_id BIGINT, warehouse_id BIGINT, status VARCHAR(30), order_date DATE, expected_date DATE, total_amount NUMERIC(19,2), notes VARCHAR(1000), created_by BIGINT, approved_by BIGINT, approved_at TIMESTAMPTZ, created_at TIMESTAMPTZ, updated_at TIMESTAMPTZ, PRIMARY KEY(rev,id));
CREATE TABLE purchase_order_items_aud (id BIGINT NOT NULL, rev INTEGER NOT NULL REFERENCES revinfo(rev), revtype SMALLINT, purchase_order_id BIGINT, product_id BIGINT, quantity NUMERIC(19,3), received_quantity NUMERIC(19,3), unit_cost NUMERIC(19,2), line_total NUMERIC(19,2), PRIMARY KEY(rev,id));

INSERT INTO request_maps(name, path_pattern, http_method, priority) VALUES
    ('View purchasing', '/api/v1/purchasing/**', 'GET', 70),
    ('Manage suppliers and drafts', '/api/v1/purchasing/**', 'POST', 71),
    ('Update suppliers and drafts', '/api/v1/purchasing/**', 'PUT', 72);
INSERT INTO request_map_roles(request_map_id, role_id)
SELECT request_map.id, role.id FROM request_maps request_map CROSS JOIN roles role WHERE request_map.name = 'View purchasing';
INSERT INTO request_map_roles(request_map_id, role_id)
SELECT request_map.id, role.id FROM request_maps request_map JOIN roles role ON role.name IN ('ADMIN','MANAGER','WAREHOUSE_EMPLOYEE') WHERE request_map.name = 'Manage suppliers and drafts';
INSERT INTO request_map_roles(request_map_id, role_id)
SELECT request_map.id, role.id FROM request_maps request_map JOIN roles role ON role.name IN ('ADMIN','MANAGER') WHERE request_map.name = 'Update suppliers and drafts';
