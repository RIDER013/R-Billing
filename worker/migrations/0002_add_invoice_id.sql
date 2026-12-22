-- Apply only to an existing payment_orders table created before invoice_id was added.
-- Run exactly once; fresh databases already get this column from schema.sql.
ALTER TABLE payment_orders ADD COLUMN invoice_id TEXT NOT NULL DEFAULT '';
