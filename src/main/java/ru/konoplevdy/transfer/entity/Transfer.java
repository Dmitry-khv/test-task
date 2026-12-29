package ru.konoplevdy.transfer.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.math.BigDecimal;
import java.util.UUID;

/** Перевод с ключом идемпотентности и реквизитами операции. */
@Entity
@Table(name = "transfers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Transfer {
    @Id
    private UUID id;

    @Column(name = "idempotency_key", length = 128, unique = true)
    private String idempotencyKey;

    @Column(name = "from_account_id")
    private UUID fromAccountId;

    @Column(name = "to_account_id")
    private UUID toAccountId;

    @Column(precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    private TransferStatus status;

    /** Создаёт перевод в ожидании дальнейшей обработки. */
    public static Transfer pending(UUID id, String idempotencyKey, UUID fromAccountId,
                                   UUID toAccountId, BigDecimal amount, String currency) {
        return new Transfer(id, idempotencyKey, fromAccountId, toAccountId, amount, currency,
                TransferStatus.PENDING);
    }

    /** Сравнивает реквизиты без учёта идентификатора перевода, его статуса и масштаба суммы. */
    public boolean hasSameDetails(Transfer other) {
        return fromAccountId.equals(other.fromAccountId)
                && toAccountId.equals(other.toAccountId)
                && currency.equals(other.currency)
                && amount.compareTo(other.amount) == 0;
    }
}
