package ru.konoplevdy.transfer;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/** Проверяет документацию схемы после применения миграций. */
class MigrationTest extends BaseApplicationTest {
    @Test
    void allTablesAndColumnsHaveComments() {
        assertThat(db.queryForList("""
                SELECT DISTINCT c.relname FROM pg_class c
                JOIN pg_attribute a ON a.attrelid = c.oid
                WHERE c.relnamespace = current_schema()::regnamespace
                  AND c.relname IN ('accounts', 'transfers', 'outbox_events')
                  AND a.attnum > 0 AND NOT a.attisdropped
                GROUP BY c.oid, c.relname
                HAVING length(obj_description(c.oid, 'pg_class')) > 0
                   AND bool_and(coalesce(length(col_description(c.oid, a.attnum)), 0) > 0)
                """, String.class)).containsExactlyInAnyOrder("accounts", "transfers", "outbox_events");
    }
}
