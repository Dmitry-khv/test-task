package ru.konoplevdy.transfer.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.konoplevdy.transfer.entity.Transfer;

/** Регистрирует запросы и читает результаты повторных обращений. */
public interface TransferRepository extends JpaRepository<Transfer, UUID> {
    /** Уникальный индекс сериализует вставки с одним ключом. При конфликте возвращается 0. */
    @Modifying
    @Query(value = """
            INSERT INTO transfers (id, idempotency_key, from_account_id, to_account_id, amount, currency, status)
            VALUES (:#{#t.id}, :#{#t.idempotencyKey}, :#{#t.fromAccountId}, :#{#t.toAccountId},
                    :#{#t.amount}, :#{#t.currency}, :#{#t.status.name()})
            ON CONFLICT (idempotency_key) DO NOTHING
            """, nativeQuery = true)
    int insert(@Param("t") Transfer transfer);

    /** Отдельный запрос на READ COMMITTED видит результат завершившейся транзакции. */
    Optional<Transfer> findByIdempotencyKey(String key);
}
