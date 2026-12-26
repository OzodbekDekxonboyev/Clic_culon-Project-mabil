CREATE TABLE transport_cards (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    card_number_fingerprint VARCHAR(64) NOT NULL,
    card_last4 VARCHAR(4) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    type VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_transport_cards_fingerprint UNIQUE (card_number_fingerprint),
    CONSTRAINT ck_transport_cards_status CHECK (status IN ('ACTIVE', 'BLOCKED', 'EXPIRED')),
    CONSTRAINT ck_transport_cards_type CHECK (type IN ('MAIN', 'RESERVE'))
);

CREATE UNIQUE INDEX uq_transport_cards_one_main_per_user
    ON transport_cards (user_id) WHERE type = 'MAIN';
CREATE INDEX idx_transport_cards_user_status ON transport_cards (user_id, status);

CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    wallet_id UUID NOT NULL REFERENCES wallets (id) ON DELETE RESTRICT,
    card_id UUID REFERENCES transport_cards (id) ON DELETE RESTRICT,
    terminal_id UUID,
    tariff_id UUID,
    original_transaction_id UUID REFERENCES transactions (id) ON DELETE RESTRICT,
    idempotency_key VARCHAR(100) NOT NULL,
    request_fingerprint VARCHAR(64) NOT NULL,
    type VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'UZS',
    balance_before NUMERIC(19, 2),
    balance_after NUMERIC(19, 2),
    mode VARCHAR(20) NOT NULL,
    failure_code VARCHAR(50),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_transactions_user_idempotency UNIQUE (user_id, idempotency_key),
    CONSTRAINT ck_transactions_type CHECK (type IN ('TOP_UP', 'TRANSPORT_PAYMENT', 'REFUND')),
    CONSTRAINT ck_transactions_status CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'REVERSED')),
    CONSTRAINT ck_transactions_amount CHECK (amount > 0 AND amount = trunc(amount, 0)),
    CONSTRAINT ck_transactions_currency CHECK (currency = 'UZS'),
    CONSTRAINT ck_transactions_mode CHECK (mode = 'TEST'),
    CONSTRAINT ck_transactions_success_balances CHECK (
        status <> 'SUCCESS' OR (balance_before IS NOT NULL AND balance_after IS NOT NULL)
    ),
    CONSTRAINT ck_transactions_top_up_refs CHECK (
        type <> 'TOP_UP' OR (card_id IS NULL AND terminal_id IS NULL AND tariff_id IS NULL)
    )
);

CREATE INDEX idx_transactions_user_occurred ON transactions (user_id, occurred_at DESC, id DESC);
CREATE INDEX idx_transactions_status_occurred ON transactions (status, occurred_at);