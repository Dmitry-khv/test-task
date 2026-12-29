package ru.konoplevdy.transfer.dto;

import ru.konoplevdy.transfer.entity.Transfer;
import ru.konoplevdy.transfer.entity.TransferStatus;

import java.util.UUID;

/** Идентификатор и текущий статус принятого перевода. */
public record TransferResponse(UUID id, TransferStatus status) {
    /** Формирует ответ по новому или ранее созданному переводу. */
    public static TransferResponse from(Transfer transfer) {
        return new TransferResponse(transfer.getId(), transfer.getStatus());
    }
}
