package ru.konoplevdy.transfer;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Удаляет данные сценария, сохраняя историю миграций Liquibase. */
@Component
record AfterEachTestCleaner(JdbcTemplate db) {
    void clean() {
        db.execute("TRUNCATE accounts, transfers, outbox_events");
    }
}
