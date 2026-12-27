ALTER TABLE transactions
    ADD COLUMN user_id BIGINT NOT NULL REFERENCES users (id);

ALTER TABLE transactions
    DROP CONSTRAINT transactions_idempotency_key_key;

ALTER TABLE transactions
    ADD CONSTRAINT uq_transactions_user_idempotency
        UNIQUE (user_id, idempotency_key);

CREATE INDEX idx_transactions_user_created_at
    ON transactions (user_id, created_at DESC);


ALTER TABLE transactions
    ADD CONSTRAINT chk_transactions_type_accounts
        CHECK (
            (type = 'DEPOSIT' AND from_account_id IS NULL AND to_account_id IS NOT NULL)
                OR (type = 'WITHDRAWAL' AND from_account_id IS NOT NULL AND to_account_id IS NULL)
                OR (type = 'TRANSFER' AND from_account_id IS NOT NULL AND to_account_id IS NOT NULL
                AND from_account_id <> to_account_id AND category_id IS NULL)
            );


ALTER TABLE budgets
    ADD COLUMN currency VARCHAR(3) NOT NULL;

ALTER TABLE budgets
    DROP CONSTRAINT budgets_user_id_category_id_month_year_key;

ALTER TABLE budgets
    ADD CONSTRAINT uq_budgets_user_category_month_currency
        UNIQUE (user_id, category_id, month_year, currency);