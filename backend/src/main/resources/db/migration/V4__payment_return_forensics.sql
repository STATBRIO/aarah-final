-- Browser return forensics (PayGlocal hosted-checkout debugging)
ALTER TABLE payment_transactions
    ADD COLUMN IF NOT EXISTS return_forensics_json TEXT;
