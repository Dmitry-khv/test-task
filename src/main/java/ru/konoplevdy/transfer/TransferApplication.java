package ru.konoplevdy.transfer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Точка входа приложения. */
@SpringBootApplication
public class TransferApplication {
    /** Запускает контекст и миграции. При ошибке инициализации запуск прерывается. */
    public static void main(String[] args) {
        SpringApplication.run(TransferApplication.class, args);
    }
}
