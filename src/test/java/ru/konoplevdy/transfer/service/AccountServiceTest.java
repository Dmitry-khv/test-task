package ru.konoplevdy.transfer.service;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import ru.konoplevdy.transfer.BaseApplicationTest;
import ru.konoplevdy.transfer.exception.InsufficientFunds;

import static org.assertj.core.api.Assertions.*;

/** Проверяет списание через транзакционный прокси Spring. */
class AccountServiceTest extends BaseApplicationTest {
    @Autowired AccountService accounts;
    @Autowired TransactionTemplate transaction;

    @Test
    void requiresTransaction() {
        assertThatExceptionOfType(IllegalTransactionStateException.class)
                .isThrownBy(() -> accounts.debitAccount(UUID.randomUUID(), BigDecimal.ONE, "RUB"));
    }

    @Test
    void rejectsNegativeAmount() {
        assertThatIllegalArgumentException().isThrownBy(() -> transaction.executeWithoutResult(
                tx -> accounts.debitAccount(UUID.randomUUID(), BigDecimal.ONE.negate(), "RUB")));
    }

    @Test
    void insufficientFundsRollBackEarlierDebit() {
        UUID id = UUID.randomUUID();
        db.update("INSERT INTO accounts VALUES (?, 1, 'RUB')", id);
        assertThatExceptionOfType(InsufficientFunds.class).isThrownBy(() -> transaction.executeWithoutResult(tx -> {
            accounts.debitAccount(id, BigDecimal.ONE, "RUB");
            accounts.debitAccount(id, BigDecimal.ONE, "RUB");
        }));
        assertThat(db.queryForObject("SELECT balance FROM accounts WHERE id = ?", BigDecimal.class, id))
                .isEqualByComparingTo(BigDecimal.ONE);
    }
}
