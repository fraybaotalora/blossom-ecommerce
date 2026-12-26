-- The key a client sends to repeat a purchase safely. Orders placed before it existed keep it empty,
-- and empty keys never clash with each other in a unique constraint.
ALTER TABLE orders
    ADD COLUMN idempotency_key UUID,
    ADD CONSTRAINT uq_orders_user_idempotency_key UNIQUE (user_id, idempotency_key);
