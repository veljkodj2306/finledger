CREATE TABLE users
(
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(150) NOT NULL,
    role          VARCHAR(30)  NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);


CREATE TABLE accounts
(
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT         NOT NULL REFERENCES users (id),
    account_number VARCHAR(34)    NOT NULL UNIQUE,
    currency       VARCHAR(3)     NOT NULL,
    balance        NUMERIC(19, 4) NOT NULL DEFAULT 0.0000 CHECK ( balance >= 0 ),
    status         VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    version        BIGINT         NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE TABLE categories
(
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    type VARCHAR(20)  NOT NULL CHECK ( type IN ('INCOME', 'EXPENSE'))
);

CREATE TABLE budgets
(
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT         NOT NULL REFERENCES users (id),
    category_id   BIGINT         NOT NULL REFERENCES categories (id),
    monthly_limit NUMERIC(19, 4) NOT NULL CHECK ( monthly_limit > 0 ),
    month_year    VARCHAR(7)     NOT NULL CHECK (month_year ~ '^[0-9]{4}-(0[1-9]|1[0-2])$'),
    UNIQUE (user_id, category_id, month_year)
);

CREATE TABLE transactions
(
    id              BIGSERIAL PRIMARY KEY,
    idempotency_key VARCHAR(100)   NOT NULL UNIQUE,
    from_account_id BIGINT REFERENCES accounts (id),
    to_account_id   BIGINT REFERENCES accounts (id),
    category_id     BIGINT REFERENCES categories (id),
    amount          NUMERIC(19, 4) NOT NULL CHECK ( amount > 0 ),
    type            VARCHAR(20)    NOT NULL CHECK ( type IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER')),
    status          VARCHAR(20)    NOT NULL DEFAULT 'COMPLETED',
    description     VARCHAR(255),
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transactions_from_account_created_at ON transactions (from_account_id, created_at);
CREATE INDEX idx_transactions_to_account_created_at ON transactions (to_account_id, created_at);