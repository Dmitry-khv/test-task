package ru.konoplevdy.transfer.outbox;

import ru.konoplevdy.transfer.event.TransferCreated;

import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Регистрирует событие в транзакции перевода. Доставкой управляет внешний коннектор. */
@Slf4j
@Service
public class OutboxService {
    private final OutboxRepository events;

    OutboxService(OutboxRepository events) {
        this.events = events;
    }

    /**
     * Сохраняет событие в транзакции создания перевода.
     * После commit Debezium публикует событие в Kafka через CDC.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordTransferCreated(UUID transferId) {
        OutboxEvent event = events.save(new OutboxEvent(new TransferCreated(transferId)));
        log.debug("Подготовлено событие {} для перевода {}, топик {}", event.getId(), transferId, event.getTopic());
    }
}
