package ru.konoplevdy.transfer.outbox;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Сохраняет события в транзакции перевода. */
interface OutboxRepository extends JpaRepository<OutboxEvent, UUID> {}
