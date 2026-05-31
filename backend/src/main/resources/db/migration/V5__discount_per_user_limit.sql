-- Explicit per-customer redemption cap (null = unlimited unless once_per_customer / welcome rules apply in code).
ALTER TABLE discounts ADD COLUMN IF NOT EXISTS per_user_limit INTEGER;

UPDATE discounts SET per_user_limit = 1 WHERE once_per_customer IS TRUE AND per_user_limit IS NULL;

-- Welcome campaign codes are single-use per customer by business policy.
UPDATE discounts
SET per_user_limit = 1
WHERE per_user_limit IS NULL
  AND upper(code) LIKE 'WELCOME%';
