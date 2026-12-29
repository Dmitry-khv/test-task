package ru.konoplevdy.transfer;

import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Общий контекст интеграционных тестов с изолированной PostgreSQL. */
@SpringBootTest(classes = TransferApplication.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ContextConfiguration(initializers = PostgresInitializer.class)
@ActiveProfiles(value = "test", inheritProfiles = false)
public abstract class BaseApplicationTest {
    @Autowired protected JdbcTemplate db;
    @Autowired private AfterEachTestCleaner cleaner;

    @AfterEach
    final void cleanUp() {
        cleaner.clean();
    }
}
