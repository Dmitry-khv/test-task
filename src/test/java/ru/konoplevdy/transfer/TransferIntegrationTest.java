package ru.konoplevdy.transfer;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.transaction.IllegalTransactionStateException;
import ru.konoplevdy.transfer.outbox.OutboxService;
import ru.konoplevdy.transfer.dto.CreateTransfer;
import ru.konoplevdy.transfer.entity.TransferStatus;
import ru.konoplevdy.transfer.exception.AccountNotFound;
import ru.konoplevdy.transfer.exception.CurrencyMismatch;
import ru.konoplevdy.transfer.exception.IdempotencyConflict;
import ru.konoplevdy.transfer.exception.InsufficientFunds;
import ru.konoplevdy.transfer.service.TransferService;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import static org.assertj.core.api.Assertions.*;

/** Проверяет реальные ограничения PostgreSQL и независимые транзакции. */
class TransferIntegrationTest extends BaseApplicationTest {
    @Autowired TransferService service;
    @Autowired OutboxService outboxService;
    private final UUID from = UUID.randomUUID();
    private final UUID to = UUID.randomUUID();

    @BeforeEach
    void setup() {
        db.update("INSERT INTO accounts VALUES (?, 100, 'RUB')", from);
    }

    private CreateTransfer command(String amount) {
        return new CreateTransfer(from, to, new BigDecimal(amount), "RUB");
    }

    private void checkState(String balance, int count) {
        assertThat(db.queryForObject("SELECT balance FROM accounts", BigDecimal.class)).isEqualTo(new BigDecimal(balance));
        assertThat(db.queryForObject("SELECT count(*) FROM transfers", Integer.class)).isEqualTo(count);
        assertThat(db.queryForObject("SELECT count(*) FROM outbox_events", Integer.class)).isEqualTo(count);
    }

    @Test
    void outboxRequiresTransaction() {
        assertThatExceptionOfType(IllegalTransactionStateException.class)
                .isThrownBy(() -> outboxService.recordTransferCreated(UUID.randomUUID()));
        checkState("100.00", 0);
    }

    private void assertInvalid(CreateTransfer cmd, String key) {
        assertThatExceptionOfType(ConstraintViolationException.class)
                .isThrownBy(() -> service.create(cmd, key));
        checkState("100.00", 0);
    }

    @Test
    void rejectsMissingOrIdenticalAccounts() {
        assertInvalid(null, "key");
        assertInvalid(new CreateTransfer(null, to, BigDecimal.ONE, "RUB"), "key");
        assertInvalid(new CreateTransfer(from, null, BigDecimal.ONE, "RUB"), "key");
        assertInvalid(new CreateTransfer(from, from, BigDecimal.ONE, "RUB"), "key");
    }

    @Test
    void rejectsInvalidKeys() {
        assertInvalid(command("1"), null);
        assertInvalid(command("1"), "  ");
        assertInvalid(command("1"), "k".repeat(129));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"rub", "RU", "RUBB", "R1B", " "})
    void rejectsInvalidCurrency(String currency) {
        assertInvalid(new CreateTransfer(from, to, BigDecimal.ONE, currency), "key");
    }

    @Test
    void rejectsInvalidAmounts() {
        assertInvalid(new CreateTransfer(from, to, null, "RUB"), "key");
        for (String amount : List.of("0", "-1", "1.001", "1.000", "100000000000000000")) {
            assertInvalid(command(amount), "key");
        }
    }

    @Test
    void rejectsChangesToEitherAccountOrCurrency() {
        service.create(command("1"), "key");
        for (CreateTransfer changed : List.of(
                new CreateTransfer(UUID.randomUUID(), to, BigDecimal.ONE, "RUB"),
                new CreateTransfer(from, UUID.randomUUID(), BigDecimal.ONE, "RUB"),
                new CreateTransfer(from, to, BigDecimal.ONE, "USD"))) {
            assertThatExceptionOfType(IdempotencyConflict.class).isThrownBy(() -> service.create(changed, "key"));
        }
        checkState("99.00", 1);
    }

    @Test
    void replayAndConflict() {
        var result = service.create(command("100"), "key");
        assertThat(result.status()).isEqualTo(TransferStatus.PENDING);
        assertThat(db.queryForObject("""
                SELECT count(*) FROM outbox_events
                WHERE topic = 'transfer-created' AND type = 'TransferCreated'
                  AND aggregatetype = 'transfer' AND aggregateid = ?
                  AND payload = jsonb_build_object('transferId', ?::uuid)
                """, Integer.class, result.id().toString(), result.id())).isEqualTo(1);
        assertThat(service.create(command("100.00"), "key")).isEqualTo(result);
        assertThatExceptionOfType(IdempotencyConflict.class).isThrownBy(() -> service.create(command("99"), "key"));
        checkState("0.00", 1);
    }

    @Test
    void rejectedRequestsLeaveNoChanges() {
        assertThatExceptionOfType(InsufficientFunds.class).isThrownBy(() -> service.create(command("101"), "key"));
        assertThatExceptionOfType(CurrencyMismatch.class).isThrownBy(() -> service.create(
                new CreateTransfer(from, to, BigDecimal.ONE, "USD"), "key"));
        assertThatExceptionOfType(AccountNotFound.class).isThrownBy(() -> service.create(
                new CreateTransfer(to, from, BigDecimal.ONE, "RUB"), "key"));
        checkState("100.00", 0);
    }

    @Test
    void rollbackOnOutboxFailure() {
        db.execute("ALTER TABLE outbox_events ADD CONSTRAINT reject_event CHECK (false)");
        try {
            assertThatExceptionOfType(DataIntegrityViolationException.class).isThrownBy(() -> service.create(command("20"), "key"));
            checkState("100.00", 0);
        } finally {
            db.execute("ALTER TABLE outbox_events DROP CONSTRAINT reject_event");
        }
    }

    @Test
    void sameKeyDebitsOnce() throws Exception {
        var results = race(i -> service.create(command("70"), "same"));
        assertThat(results.stream().distinct().count()).isEqualTo(1L);
        checkState("30.00", 1);
    }

    @Test
    void concurrentDebitsCannotOverdraw() throws Exception {
        var results = race(i -> {
            try {
                service.create(command("30"), "key-" + i);
                return true;
            } catch (InsufficientFunds e) {
                return false;
            }
        });
        assertThat(results.stream().filter(Boolean::booleanValue).count()).isEqualTo(3L);
        checkState("10.00", 3);
    }

    private <T> List<T> race(IntFunction<T> task) throws Exception {
        var start = new CyclicBarrier(8);
        try (var pool = Executors.newFixedThreadPool(8)) {
            var futures = IntStream.range(0, 8).mapToObj(i -> pool.submit(() -> {
                start.await(10, TimeUnit.SECONDS);
                return task.apply(i);
            })).toList();
            var results = new java.util.ArrayList<T>();
            for (var future : futures) {
                results.add(future.get(20, TimeUnit.SECONDS));
            }
            return results;
        }
    }
}
