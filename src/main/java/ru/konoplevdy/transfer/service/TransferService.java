package ru.konoplevdy.transfer.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import ru.konoplevdy.transfer.dto.CreateTransfer;
import ru.konoplevdy.transfer.dto.TransferResponse;
import ru.konoplevdy.transfer.entity.Transfer;
import ru.konoplevdy.transfer.exception.AccountNotFound;
import ru.konoplevdy.transfer.exception.CurrencyMismatch;
import ru.konoplevdy.transfer.exception.IdempotencyConflict;
import ru.konoplevdy.transfer.exception.InsufficientFunds;
import ru.konoplevdy.transfer.outbox.OutboxService;
import ru.konoplevdy.transfer.repository.TransferRepository;

/**
 * Создаёт перевод, списывает средства и регистрирует событие в одной транзакции.
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class TransferService {
    private final TransferRepository transferRepository;
    private final AccountService accountService;
    private final OutboxService outboxService;

    /**
     * Возвращает новый или ранее принятый перевод. При ошибке все изменения откатываются.
     *
     * @param cmd            реквизиты и сумма списания
     * @param idempotencyKey глобально уникальный ключ запроса
     * @throws jakarta.validation.ConstraintViolationException при некорректных параметрах запроса
     * @throws IdempotencyConflict                             при изменении параметров повторного запроса
     * @throws AccountNotFound                                 если счёт списания отсутствует
     * @throws CurrencyMismatch                                при несовпадении валют
     * @throws InsufficientFunds                               если средств недостаточно
     */
    @Transactional
    public TransferResponse create(
            @NotNull @Valid CreateTransfer cmd,
            @NotBlank @Size(max = 128) String idempotencyKey
    ) {
        Transfer transfer = Transfer.pending(
                UUID.randomUUID(),
                idempotencyKey,
                cmd.fromAccountId(),
                cmd.toAccountId(),
                cmd.amount(),
                cmd.currency()
        );

        if (transferRepository.insert(transfer) == 0) {
            return handleExistingTransfer(transfer);
        }

        accountService.debitAccount(cmd.fromAccountId(), cmd.amount(), cmd.currency());
        outboxService.recordTransferCreated(transfer.getId());
        log.info("Перевод {} подготовлен к обработке", transfer.getId());
        return TransferResponse.from(transfer);
    }

    private TransferResponse handleExistingTransfer(Transfer transfer) {
        Transfer existing = transferRepository.findByIdempotencyKey(transfer.getIdempotencyKey())
                .orElseThrow(() -> new IllegalStateException(
                        "Перевод не найден после конфликта ключа идемпотентности"));

        if (!existing.hasSameDetails(transfer)) {
            log.warn("Конфликт ключа идемпотентности для перевода {}", existing.getId());
            throw new IdempotencyConflict();
        }
        log.info("Повторный запрос перевода {}", existing.getId());
        return TransferResponse.from(existing);
    }
}
