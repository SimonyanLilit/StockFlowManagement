CREATE TABLE categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE warehouses (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    location VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE products (
    id BIGSERIAL PRIMARY KEY,
    sku VARCHAR(60) NOT NULL UNIQUE,
    name VARCHAR(180) NOT NULL,
    description VARCHAR(1000),
    category_id BIGINT REFERENCES categories(id) ON DELETE SET NULL,
    unit VARCHAR(30) NOT NULL DEFAULT 'UNIT',
    unit_price NUMERIC(19,2) NOT NULL DEFAULT 0 CHECK (unit_price >= 0),
    reorder_level NUMERIC(19,3) NOT NULL DEFAULT 0 CHECK (reorder_level >= 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE stock_levels (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    warehouse_id BIGINT NOT NULL REFERENCES warehouses(id) ON DELETE CASCADE,
    quantity NUMERIC(19,3) NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(product_id, warehouse_id)
);

CREATE TABLE stock_movements (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE RESTRICT,
    warehouse_id BIGINT NOT NULL REFERENCES warehouses(id) ON DELETE RESTRICT,
    movement_type VARCHAR(20) NOT NULL CHECK (movement_type IN ('RECEIPT','ISSUE','ADJUSTMENT')),
    quantity_change NUMERIC(19,3) NOT NULL CHECK (quantity_change <> 0),
    quantity_after NUMERIC(19,3) NOT NULL CHECK (quantity_after >= 0),
    reference VARCHAR(120),
    notes VARCHAR(500),
    performed_by BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_products_name ON products(name);
CREATE INDEX idx_products_category ON products(category_id);
CREATE INDEX idx_stock_levels_product ON stock_levels(product_id);
CREATE INDEX idx_stock_movements_created ON stock_movements(created_at DESC);

CREATE TABLE categories_aud (id BIGINT NOT NULL, rev INTEGER NOT NULL REFERENCES revinfo(rev), revtype SMALLINT, name VARCHAR(120), description VARCHAR(500), created_at TIMESTAMPTZ, updated_at TIMESTAMPTZ, PRIMARY KEY(rev,id));
CREATE TABLE warehouses_aud (id BIGINT NOT NULL, rev INTEGER NOT NULL REFERENCES revinfo(rev), revtype SMALLINT, code VARCHAR(30), name VARCHAR(120), location VARCHAR(255), active BOOLEAN, created_at TIMESTAMPTZ, updated_at TIMESTAMPTZ, PRIMARY KEY(rev,id));
CREATE TABLE products_aud (id BIGINT NOT NULL, rev INTEGER NOT NULL REFERENCES revinfo(rev), revtype SMALLINT, sku VARCHAR(60), name VARCHAR(180), description VARCHAR(1000), category_id BIGINT, unit VARCHAR(30), unit_price NUMERIC(19,2), reorder_level NUMERIC(19,3), active BOOLEAN, created_at TIMESTAMPTZ, updated_at TIMESTAMPTZ, PRIMARY KEY(rev,id));
CREATE TABLE stock_levels_aud (id BIGINT NOT NULL, rev INTEGER NOT NULL REFERENCES revinfo(rev), revtype SMALLINT, product_id BIGINT, warehouse_id BIGINT, quantity NUMERIC(19,3), updated_at TIMESTAMPTZ, PRIMARY KEY(rev,id));
CREATE TABLE stock_movements_aud (id BIGINT NOT NULL, rev INTEGER NOT NULL REFERENCES revinfo(rev), revtype SMALLINT, product_id BIGINT, warehouse_id BIGINT, movement_type VARCHAR(20), quantity_change NUMERIC(19,3), quantity_after NUMERIC(19,3), reference VARCHAR(120), notes VARCHAR(500), performed_by BIGINT, created_at TIMESTAMPTZ, PRIMARY KEY(rev,id));

INSERT INTO categories(name, description) VALUES ('General', 'Default product category');
INSERT INTO warehouses(code, name, location) VALUES ('MAIN', 'Main Warehouse', 'Primary location');
