-- PayGlocal Phase 2: payment transaction lifecycle + gateway status audit fields

ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS gateway_status VARCHAR(64);
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS reason_code VARCHAR(64);
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS detailed_message TEXT;
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS raw_callback_payload TEXT;
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS raw_status_response TEXT;
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS confirmed_at TIMESTAMP;
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS last_status_check_at TIMESTAMP;
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS reconciliation_attempts INT NOT NULL DEFAULT 0;

CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_txn_gid
    ON payment_transactions (gateway_transaction_id)
    WHERE gateway_transaction_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_payment_txn_status_updated
    ON payment_transactions (status, updated_at);

CREATE INDEX IF NOT EXISTS idx_payment_txn_reconcile
    ON payment_transactions (status, confirmed_at, reconciliation_attempts, updated_at);
