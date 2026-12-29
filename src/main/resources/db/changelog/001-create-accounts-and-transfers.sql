--liquibase formatted sql
--changeset transfer:1
CREATE TABLE accounts (
    id uuid PRIMARY KEY,
    balance numeric(19,2) NOT NULL CHECK (balance >= 0),
    currency varchar(3) NOT NULL CHECK (currency ~ '^[A-Z]{3}$')
);

CREATE TABLE transfers (
    id uuid PRIMARY KEY,
    idempotency_key varchar(128) NOT NULL UNIQUE,
    from_account_id uuid NOT NULL REFERENCES accounts(id) DEFERRABLE INITIALLY DEFERRED,
    to_account_id uuid NOT NULL,
    amount numeric(19,2) NOT NULL CHECK (amount > 0),
    currency varchar(3) NOT NULL,
    status varchar(32) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    CHECK (from_account_id <> to_account_id)
);

--changeset transfer:3
COMMENT ON TABLE accounts IS 'Банковские счета, доступные для списания';
COMMENT ON COLUMN accounts.id IS 'Идентификатор счёта';
COMMENT ON COLUMN accounts.balance IS 'Остаток средств в валюте счёта';
COMMENT ON COLUMN accounts.currency IS 'Трёхбуквенный код валюты счёта';

COMMENT ON TABLE transfers IS 'Зарегистрированные денежные переводы';
COMMENT ON COLUMN transfers.id IS 'Идентификатор перевода';
COMMENT ON COLUMN transfers.idempotency_key IS 'Уникальный ключ запроса для защиты от повторного списания';
COMMENT ON COLUMN transfers.from_account_id IS 'Идентификатор счёта списания';
COMMENT ON COLUMN transfers.to_account_id IS 'Идентификатор счёта получателя';
COMMENT ON COLUMN transfers.amount IS 'Сумма перевода в валюте списания';
COMMENT ON COLUMN transfers.currency IS 'Трёхбуквенный код валюты перевода';
COMMENT ON COLUMN transfers.status IS 'Состояние перевода, PENDING означает ожидание обработки';
COMMENT ON COLUMN transfers.created_at IS 'Время регистрации перевода';
