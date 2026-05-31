-- Backfill per-customer usage rows from historical paid orders (idempotent).
INSERT INTO discount_customer_usage (discount_id, user_id, redeemed_at)
SELECT DISTINCT o.applied_discount_id, o.user_id, COALESCE(o.updated_at, o.created_at, NOW())
FROM orders o
JOIN discounts d ON d.id = o.applied_discount_id
WHERE o.applied_discount_id IS NOT NULL
  AND o.user_id IS NOT NULL
  AND o.payment_status = 'SUCCESS'
  AND (
      d.per_user_limit IS NOT NULL
      OR d.once_per_customer IS TRUE
      OR upper(d.code) LIKE 'WELCOME%'
  )
ON CONFLICT (discount_id, user_id) DO NOTHING;
