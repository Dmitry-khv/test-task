--liquibase formatted sql
--changeset transfer:2
CREATE TABLE outbox_events (
    id uuid PRIMARY KEY,
    aggregatetype varchar(100) NOT NULL,
    aggregateid varchar(255) NOT NULL,
    type varchar(100) NOT NULL,
    payload jsonb NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX outbox_created_at_idx ON outbox_events(created_at);

--changeset transfer:4
ALTER TABLE outbox_events ADD COLUMN topic varchar(255) NOT NULL DEFAULT 'transfer-created';
ALTER TABLE outbox_events ALTER COLUMN topic DROP DEFAULT;

COMMENT ON TABLE outbox_events IS 'События для публикации в Kafka через Debezium CDC';
COMMENT ON COLUMN outbox_events.id IS 'Идентификатор события для дедупликации у потребителя';
COMMENT ON COLUMN outbox_events.aggregatetype IS 'Тип агрегата, к которому относится событие';
COMMENT ON COLUMN outbox_events.aggregateid IS 'Идентификатор агрегата, используемый как ключ сообщения Kafka';
COMMENT ON COLUMN outbox_events.type IS 'Тип бизнес-события';
COMMENT ON COLUMN outbox_events.payload IS 'Содержимое сообщения в формате JSON';
COMMENT ON COLUMN outbox_events.created_at IS 'Время регистрации события в транзакции перевода';
COMMENT ON COLUMN outbox_events.topic IS 'Целевой топик Kafka';
