ALTER TABLE wallets
    DROP CONSTRAINT ck_wallets_currency,
    ALTER COLUMN currency DROP DEFAULT;

ALTER TABLE wallets
    ALTER COLUMN currency TYPE VARCHAR(3)
    USING BTRIM(currency);

ALTER TABLE wallets
    ALTER COLUMN currency SET DEFAULT 'UZS',
    ADD CONSTRAINT ck_wallets_currency CHECK (currency = 'UZS');