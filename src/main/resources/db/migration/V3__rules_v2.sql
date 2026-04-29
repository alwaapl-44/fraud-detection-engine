-- Behavioural rules added in v2 of the engine. Disabled by default for AMOUNT_SPIKE
-- since it depends on customer history and would otherwise stay quiet on a fresh DB.

INSERT INTO fraud_rule (name, description, rule_type, weight, threshold, window_minutes, enabled) VALUES
    ('device_change',
     'Customer used a different device than any seen before in the window',
     'DEVICE_CHANGE',          30, NULL, 43200, TRUE),

    ('amount_spike_3x',
     'Transaction amount is 3x or more the customer''s recent average (>=3 prior tx in window)',
     'AMOUNT_SPIKE',           35, 3.00, 43200, TRUE),

    ('new_country_for_customer',
     'Customer transacting from a country they have never used before in the window',
     'NEW_COUNTRY_FOR_CUSTOMER', 30, NULL, 43200, TRUE);
