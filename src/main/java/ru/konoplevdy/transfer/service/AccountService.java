package ru.konoplevdy.transfer.service;

import java.math.BigDecimal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.konoplevdy.transfer.entity.Account;
import ru.konoplevdy.transfer.exception.AccountNotFound;
import ru.konoplevdy.transfer.exception.CurrencyMismatch;
import ru.konoplevdy.transfer.exception.InsufficientFunds;
import ru.konoplevdy.transfer.repository.AccountRepository;

/** Выполняет списание в транзакции вызывающего сервиса. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountRepository accountRepository;

    /**
     * Списывает положительную сумму в валюте счёта.
     *
     * MANDATORY защищает от случайного вызова списания вне транзакции.
     * @throws AccountNotFound если счёт отсутствует
     * @throws CurrencyMismatch при несовпадении валют
     * @throws InsufficientFunds если средств недостаточно
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void debitAccount(UUID accountId, BigDecimal amount, String currency) {
        if (amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Недопустимая сумма списания");
        }
        if (accountRepository.debitIfSufficientFunds(accountId, amount, currency) == 1) {
            return;
        }

        // Уточняем причину только после отказа. Валюта счёта неизменна.
        Account account = accountRepository.findById(accountId).orElseThrow(() -> {
            log.warn("Списание отклонено, счёт не найден");
            return new AccountNotFound();
        });
        if (!account.getCurrency().equals(currency)) {
            log.warn("Списание отклонено, валюты не совпадают");
            throw new CurrencyMismatch();
        }
        log.warn("Списание отклонено, недостаточно средств");
        throw new InsufficientFunds();
    }
}
