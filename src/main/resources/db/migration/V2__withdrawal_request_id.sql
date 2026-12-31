ALTER TABLE account_transactions
    ADD COLUMN request_id UUID UNIQUE,
    ADD CHECK (request_id IS NULL OR type = 'WITHDRAWAL');
