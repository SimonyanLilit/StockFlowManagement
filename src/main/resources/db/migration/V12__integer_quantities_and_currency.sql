-- StockFlow quantities are discrete units. Existing fractional values are rounded once during
-- migration; positive order/transfer quantities remain at least one and movement deltas remain
-- non-zero so all existing business invariants continue to hold.

ALTER TABLE products
  ALTER COLUMN reorder_level TYPE NUMERIC(19,0) USING GREATEST(0, ROUND(reorder_level));
ALTER TABLE stock_levels
  ALTER COLUMN quantity TYPE NUMERIC(19,0) USING GREATEST(0, ROUND(quantity));

ALTER TABLE stock_movements DROP CONSTRAINT IF EXISTS stock_movements_quantity_change_check;
ALTER TABLE stock_movements
  ALTER COLUMN quantity_change TYPE NUMERIC(19,0) USING
    CASE WHEN quantity_change > 0 THEN GREATEST(1, ROUND(quantity_change))
         ELSE LEAST(-1, ROUND(quantity_change)) END,
  ALTER COLUMN quantity_after TYPE NUMERIC(19,0) USING GREATEST(0, ROUND(quantity_after));
ALTER TABLE stock_movements ADD CONSTRAINT stock_movements_quantity_change_check
  CHECK (quantity_change <> 0);

ALTER TABLE purchase_order_items
  DROP CONSTRAINT IF EXISTS purchase_order_items_quantity_check,
  DROP CONSTRAINT IF EXISTS purchase_order_items_received_quantity_check;
ALTER TABLE purchase_order_items
  ALTER COLUMN quantity TYPE NUMERIC(19,0) USING GREATEST(1, ROUND(quantity));
ALTER TABLE purchase_order_items
  ALTER COLUMN received_quantity TYPE NUMERIC(19,0) USING
    LEAST(quantity, GREATEST(0, ROUND(received_quantity)));
ALTER TABLE purchase_order_items
  ADD CONSTRAINT purchase_order_items_quantity_check CHECK (quantity > 0),
  ADD CONSTRAINT purchase_order_items_received_quantity_check
    CHECK (received_quantity >= 0 AND received_quantity <= quantity);

ALTER TABLE sales_order_items
  ALTER COLUMN quantity TYPE NUMERIC(19,0) USING GREATEST(1, ROUND(quantity));
ALTER TABLE warehouse_transfer_items
  ALTER COLUMN quantity TYPE NUMERIC(19,0) USING GREATEST(1, ROUND(quantity));

ALTER TABLE products_aud
  ALTER COLUMN reorder_level TYPE NUMERIC(19,0) USING
    CASE WHEN reorder_level IS NULL THEN NULL ELSE GREATEST(0, ROUND(reorder_level)) END;
ALTER TABLE stock_levels_aud
  ALTER COLUMN quantity TYPE NUMERIC(19,0) USING
    CASE WHEN quantity IS NULL THEN NULL ELSE GREATEST(0, ROUND(quantity)) END;
ALTER TABLE stock_movements_aud
  ALTER COLUMN quantity_change TYPE NUMERIC(19,0) USING
    CASE WHEN quantity_change IS NULL THEN NULL
         WHEN quantity_change > 0 THEN GREATEST(1, ROUND(quantity_change))
         ELSE LEAST(-1, ROUND(quantity_change)) END,
  ALTER COLUMN quantity_after TYPE NUMERIC(19,0) USING
    CASE WHEN quantity_after IS NULL THEN NULL ELSE GREATEST(0, ROUND(quantity_after)) END;
ALTER TABLE purchase_order_items_aud
  ALTER COLUMN quantity TYPE NUMERIC(19,0) USING
    CASE WHEN quantity IS NULL THEN NULL ELSE GREATEST(1, ROUND(quantity)) END,
  ALTER COLUMN received_quantity TYPE NUMERIC(19,0) USING
    CASE WHEN received_quantity IS NULL THEN NULL ELSE GREATEST(0, ROUND(received_quantity)) END;
ALTER TABLE sales_order_items_aud
  ALTER COLUMN quantity TYPE NUMERIC(19,0) USING
    CASE WHEN quantity IS NULL THEN NULL ELSE GREATEST(1, ROUND(quantity)) END;
ALTER TABLE warehouse_transfer_items_aud
  ALTER COLUMN quantity TYPE NUMERIC(19,0) USING
    CASE WHEN quantity IS NULL THEN NULL ELSE GREATEST(1, ROUND(quantity)) END;
