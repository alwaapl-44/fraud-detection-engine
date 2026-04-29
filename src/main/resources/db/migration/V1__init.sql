CREATE TABLE admin_user (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(64) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(16) NOT NULL,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE customer (
    id          BIGSERIAL PRIMARY KEY,
    full_name   VARCHAR(128) NOT NULL,
    email       VARCHAR(128) NOT NULL UNIQUE,
    country     VARCHAR(2) NOT NULL,
    status      VARCHAR(16) NOT NULL,
    risk_tier   VARCHAR(16) NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE fraud_rule (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(64) NOT NULL UNIQUE,
    description     VARCHAR(256),
    rule_type       VARCHAR(32) NOT NULL,
    weight          INT NOT NULL,
    threshold       NUMERIC(19, 2),
    window_minutes  INT,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE transaction_event (
    id           BIGSERIAL PRIMARY KEY,
    customer_id  BIGINT NOT NULL REFERENCES customer(id),
    amount       NUMERIC(19, 2) NOT NULL,
    currency     VARCHAR(3) NOT NULL,
    merchant     VARCHAR(128) NOT NULL,
    country      VARCHAR(2) NOT NULL,
    ip_address   VARCHAR(64),
    device_id    VARCHAR(128),
    timestamp    TIMESTAMP WITH TIME ZONE NOT NULL,
    status       VARCHAR(16) NOT NULL,
    risk_score   INT NOT NULL DEFAULT 0
);
CREATE INDEX idx_transaction_customer ON transaction_event(customer_id);
CREATE INDEX idx_transaction_timestamp ON transaction_event(timestamp DESC);
CREATE INDEX idx_transaction_status ON transaction_event(status);

CREATE TABLE rule_evaluation (
    id              BIGSERIAL PRIMARY KEY,
    transaction_id  BIGINT NOT NULL REFERENCES transaction_event(id),
    rule_id         BIGINT NOT NULL REFERENCES fraud_rule(id),
    triggered       BOOLEAN NOT NULL,
    evaluated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_rule_evaluation_tx ON rule_evaluation(transaction_id);

CREATE TABLE alert (
    id                BIGSERIAL PRIMARY KEY,
    transaction_id    BIGINT NOT NULL REFERENCES transaction_event(id),
    severity          VARCHAR(16) NOT NULL,
    status            VARCHAR(16) NOT NULL,
    triggered_rules   VARCHAR(512),
    notes             VARCHAR(1024),
    resolved_by       VARCHAR(64),
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_alert_status ON alert(status);
CREATE INDEX idx_alert_created ON alert(created_at DESC);

CREATE TABLE audit_log (
    id           BIGSERIAL PRIMARY KEY,
    actor        VARCHAR(64) NOT NULL,
    action       VARCHAR(64) NOT NULL,
    entity_type  VARCHAR(64),
    entity_id    VARCHAR(64),
    details      VARCHAR(1024),
    occurred_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_audit_log_occurred ON audit_log(occurred_at DESC);
