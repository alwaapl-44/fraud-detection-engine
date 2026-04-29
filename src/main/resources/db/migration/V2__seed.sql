-- Default fraud rules. Weights sum well above 100 across multi-rule trips, so the engine caps at 100.

INSERT INTO fraud_rule (name, description, rule_type, weight, threshold, window_minutes, enabled) VALUES
    ('high_amount',              'Transaction amount above threshold',                     'HIGH_AMOUNT',              40, 5000.00,  NULL, TRUE),
    ('velocity_5_per_30min',     'More than N transactions in M minutes for same customer','VELOCITY',                 35, 5,        30,   TRUE),
    ('blocked_customer',         'Customer status is BLOCKED',                             'BLOCKED_CUSTOMER',         60, NULL,     NULL, TRUE),
    ('new_customer_high_amount', 'Customer registered recently and transaction is large',  'NEW_CUSTOMER_HIGH_AMOUNT', 45, 1000.00,  60,   TRUE),
    ('country_mismatch',         'Transaction country differs from customer home country', 'COUNTRY_MISMATCH',         25, NULL,     NULL, TRUE);

-- Sample customers for demo purposes.

INSERT INTO customer (full_name, email, country, status, risk_tier) VALUES
    ('Alice Johnson', 'alice@example.com', 'US', 'ACTIVE',  'LOW'),
    ('Bruno Mendes',  'bruno@example.com', 'BR', 'ACTIVE',  'MEDIUM'),
    ('Chen Li',       'chen@example.com',  'SG', 'ACTIVE',  'LOW'),
    ('Diana Ruiz',    'diana@example.com', 'ES', 'BLOCKED', 'HIGH');
