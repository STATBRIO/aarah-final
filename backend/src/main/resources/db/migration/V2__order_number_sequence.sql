-- Short public order numbers for NEW orders (ARH-1001, ARH-1002, …).
-- Does NOT alter existing orders.order_number values.

CREATE TABLE IF NOT EXISTS order_number_counter (
    counter_key VARCHAR(32) PRIMARY KEY,
    next_value BIGINT NOT NULL
);

INSERT INTO order_number_counter (counter_key, next_value)
VALUES ('DEFAULT', 1000)
ON CONFLICT (counter_key) DO NOTHING;
