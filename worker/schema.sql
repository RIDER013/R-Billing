CREATE TABLE IF NOT EXISTS payment_orders (
  razorpay_order_id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  invoice_id TEXT NOT NULL DEFAULT '',
  amount_paise INTEGER NOT NULL,
  currency TEXT NOT NULL,
  payment_id TEXT,
  payment_status TEXT NOT NULL,
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_payment_orders_user ON payment_orders(user_id);
CREATE TABLE IF NOT EXISTS webhook_events (
  event_id TEXT PRIMARY KEY,
  event_type TEXT NOT NULL,
  received_at INTEGER NOT NULL
);
