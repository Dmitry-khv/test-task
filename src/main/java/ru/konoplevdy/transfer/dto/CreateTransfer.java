package ru.konoplevdy.transfer.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.UUID;

/** Параметры перевода в валюте с двумя знаками после запятой. */
public record CreateTransfer(
        @NotNull UUID fromAccountId,
        @NotNull UUID toAccountId,
        @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency
) {
    /** Наличие каждого идентификатора проверяется отдельно через NotNull. */
    @AssertTrue(message = "Счета отправителя и получателя должны различаться")
    public boolean isDifferentAccounts() {
        return fromAccountId == null || !fromAccountId.equals(toAccountId);
    }
}
