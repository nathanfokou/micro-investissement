CREATE TABLE users (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email      VARCHAR(255) NOT NULL,
    full_name  VARCHAR(150) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_users_email ON users (lower(email));

CREATE TABLE accounts (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL REFERENCES users (id),
    name       VARCHAR(100)  NOT NULL,
    balance    NUMERIC(19,2) NOT NULL DEFAULT 0 CHECK (balance >= 0),
    status     VARCHAR(10)   NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'CLOSED')),
    is_default BOOLEAN       NOT NULL DEFAULT FALSE,
    version    BIGINT        NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (user_id, name)
);

CREATE UNIQUE INDEX ux_accounts_default ON accounts (user_id) WHERE is_default;

CREATE TABLE purchases (
    id              UUID PRIMARY KEY,
    account_id      UUID        NOT NULL REFERENCES accounts (id),
    description     VARCHAR(255),
    amount          NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    round_up        NUMERIC(19,2) GENERATED ALWAYS AS (CEIL(amount) - amount) STORED,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (id, account_id)
);

CREATE TABLE account_transactions (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id    UUID        NOT NULL REFERENCES accounts (id),
    type          VARCHAR(20)   NOT NULL CHECK (type IN ('ROUND_UP', 'MONTHLY_FEE', 'WITHDRAWAL')),
    amount        NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    tax_amount    NUMERIC(19,2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0 AND tax_amount <= amount),
    balance_after NUMERIC(19,2) NOT NULL CHECK (balance_after >= 0),
    purchase_id   UUID UNIQUE,
    fee_period    DATE CHECK (EXTRACT(DAY FROM fee_period) = 1),
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    FOREIGN KEY (purchase_id, account_id) REFERENCES purchases (id, account_id),
    CHECK ((type = 'ROUND_UP')    = (purchase_id IS NOT NULL)),
    CHECK ((type = 'MONTHLY_FEE') = (fee_period IS NOT NULL)),
    CHECK (type = 'WITHDRAWAL' OR tax_amount = 0),
    UNIQUE (account_id, fee_period)
);

CREATE INDEX ix_purchases_history ON purchases (account_id, created_at DESC);
CREATE INDEX ix_transactions_history ON account_transactions (account_id, created_at DESC);
