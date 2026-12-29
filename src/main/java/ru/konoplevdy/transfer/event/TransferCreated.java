package ru.konoplevdy.transfer.event;

import java.util.UUID;

/** Событие создания перевода для внешней обработки. */
public record TransferCreated(UUID transferId) {}
