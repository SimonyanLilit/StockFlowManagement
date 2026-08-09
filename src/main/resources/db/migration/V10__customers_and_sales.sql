ALTER TABLE stock_movements DROP CONSTRAINT stock_movements_movement_type_check;
ALTER TABLE stock_movements ADD CONSTRAINT stock_movements_movement_type_check CHECK (movement_type IN ('RECEIPT','ISSUE','ADJUSTMENT','PURCHASE_RECEIPT','SALE'));

CREATE SEQUENCE customer_number_seq START WITH 1;
CREATE TABLE customers (
 id BIGSERIAL PRIMARY KEY, customer_number VARCHAR(30) NOT NULL UNIQUE, company_name VARCHAR(180) NOT NULL UNIQUE,
 contact_name VARCHAR(180), email VARCHAR(255), phone VARCHAR(50), address VARCHAR(500), active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE SEQUENCE sales_order_number_seq START WITH 1;
CREATE TABLE sales_orders (
 id BIGSERIAL PRIMARY KEY, order_number VARCHAR(30) NOT NULL UNIQUE, customer_id BIGINT NOT NULL REFERENCES customers(id) ON DELETE RESTRICT,
 warehouse_id BIGINT NOT NULL REFERENCES warehouses(id) ON DELETE RESTRICT, status VARCHAR(30) NOT NULL, order_date DATE NOT NULL,
 total_amount NUMERIC(19,2) NOT NULL DEFAULT 0 CHECK(total_amount>=0), notes VARCHAR(1000), created_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
 completed_by BIGINT REFERENCES users(id) ON DELETE SET NULL, completed_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, CONSTRAINT chk_sales_order_status CHECK(status IN ('DRAFT','SUBMITTED','COMPLETED','CANCELLED'))
);
CREATE TABLE sales_order_items (
 id BIGSERIAL PRIMARY KEY, sales_order_id BIGINT NOT NULL REFERENCES sales_orders(id) ON DELETE CASCADE, product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
 quantity NUMERIC(19,3) NOT NULL CHECK(quantity>0), unit_price NUMERIC(19,2) NOT NULL CHECK(unit_price>=0), line_total NUMERIC(19,2) NOT NULL CHECK(line_total>=0), UNIQUE(sales_order_id,product_id)
);
CREATE INDEX idx_customers_active_name ON customers(active,company_name); CREATE INDEX idx_sales_orders_status_date ON sales_orders(status,order_date DESC); CREATE INDEX idx_sales_orders_customer ON sales_orders(customer_id);
CREATE TABLE customers_aud (id BIGINT NOT NULL,rev INTEGER NOT NULL REFERENCES revinfo(rev),revtype SMALLINT,customer_number VARCHAR(30),company_name VARCHAR(180),contact_name VARCHAR(180),email VARCHAR(255),phone VARCHAR(50),address VARCHAR(500),active BOOLEAN,created_at TIMESTAMPTZ,updated_at TIMESTAMPTZ,PRIMARY KEY(rev,id));
CREATE TABLE sales_orders_aud (id BIGINT NOT NULL,rev INTEGER NOT NULL REFERENCES revinfo(rev),revtype SMALLINT,order_number VARCHAR(30),customer_id BIGINT,warehouse_id BIGINT,status VARCHAR(30),order_date DATE,total_amount NUMERIC(19,2),notes VARCHAR(1000),created_by BIGINT,completed_by BIGINT,completed_at TIMESTAMPTZ,created_at TIMESTAMPTZ,updated_at TIMESTAMPTZ,PRIMARY KEY(rev,id));
CREATE TABLE sales_order_items_aud (id BIGINT NOT NULL,rev INTEGER NOT NULL REFERENCES revinfo(rev),revtype SMALLINT,sales_order_id BIGINT,product_id BIGINT,quantity NUMERIC(19,3),unit_price NUMERIC(19,2),line_total NUMERIC(19,2),PRIMARY KEY(rev,id));
INSERT INTO request_maps(name,path_pattern,http_method,priority) VALUES ('View sales','/api/v1/sales/**','GET',80),('Manage sales','/api/v1/sales/**','POST',81),('Update sales','/api/v1/sales/**','PUT',82);
INSERT INTO request_map_roles(request_map_id,role_id) SELECT rm.id,r.id FROM request_maps rm CROSS JOIN roles r WHERE rm.name='View sales';
INSERT INTO request_map_roles(request_map_id,role_id) SELECT rm.id,r.id FROM request_maps rm JOIN roles r ON r.name IN ('ADMIN','MANAGER','SALES_EMPLOYEE') WHERE rm.name IN ('Manage sales','Update sales');
