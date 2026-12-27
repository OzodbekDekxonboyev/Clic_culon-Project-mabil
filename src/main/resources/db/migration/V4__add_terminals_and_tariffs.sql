CREATE TABLE terminals (
    id UUID PRIMARY KEY,
    terminal_code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    transport_type VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    mode VARCHAR(20) NOT NULL DEFAULT 'TEST',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_terminals_transport_type CHECK (transport_type IN ('BUS', 'METRO')),
    CONSTRAINT ck_terminals_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'MAINTENANCE')),
    CONSTRAINT ck_terminals_mode CHECK (mode IN ('TEST', 'PRODUCTION'))
);

CREATE INDEX idx_terminals_status_type ON terminals (status, transport_type);

CREATE TABLE tariffs (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    transport_type VARCHAR(20) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'UZS',
    effective_from TIMESTAMPTZ NOT NULL,
    effective_to TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_tariffs_transport_type CHECK (transport_type IN ('BUS', 'METRO')),
    CONSTRAINT ck_tariffs_amount CHECK (amount > 0 AND amount = trunc(amount, 0)),
    CONSTRAINT ck_tariffs_currency CHECK (currency = 'UZS'),
    CONSTRAINT ck_tariffs_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_tariffs_effective_range CHECK (effective_to IS NULL OR effective_to > effective_from),
    CONSTRAINT uq_tariffs_name_transport_type UNIQUE (name, transport_type)
);

CREATE INDEX idx_tariffs_current_lookup ON tariffs (transport_type, status, effective_from DESC);

ALTER TABLE transactions
    ADD CONSTRAINT fk_transactions_terminal FOREIGN KEY (terminal_id) REFERENCES terminals (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_transactions_tariff FOREIGN KEY (tariff_id) REFERENCES tariffs (id) ON DELETE RESTRICT;

ALTER TABLE transactions
    ADD CONSTRAINT ck_transactions_payment_refs CHECK (
        type <> 'TRANSPORT_PAYMENT' OR (card_id IS NOT NULL AND terminal_id IS NOT NULL AND tariff_id IS NOT NULL)
    );

CREATE INDEX idx_transactions_terminal_occurred ON transactions (terminal_id, occurred_at DESC);