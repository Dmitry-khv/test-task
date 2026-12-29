package ru.konoplevdy.transfer.repository;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import ru.konoplevdy.transfer.entity.Account;

/** Изменяет баланс непосредственно в PostgreSQL. */
public interface AccountRepository extends JpaRepository<Account, UUID> {
    /** После ожидания конкурентного списания PostgreSQL повторно проверяет остаток. При отказе возвращается 0. */
    @Modifying
    @Query("""
            UPDATE Account a SET a.balance = a.balance - :amount
            WHERE a.id = :accountId AND a.currency = :currency AND a.balance >= :amount
            """)
    int debitIfSufficientFunds(UUID accountId, BigDecimal amount, String currency);
}
