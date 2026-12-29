# Сервис денежных переводов

Сервис списывает средства со счёта отправителя, создаёт перевод в статусе `PENDING` и сохраняет событие для последующей публикации в Kafka. Все три операции выполняются в одной транзакции PostgreSQL.

При повторном запросе с тем же ключом и реквизитами сервис возвращает существующий перевод без повторного списания.

[![Сборка и тесты](https://github.com/Dmitry-khv/test-task/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/Dmitry-khv/test-task/actions/workflows/build.yml)

## Запуск проекта и тестов

Нужны JDK 25 и Docker. Для тестов Testcontainers сам поднимает PostgreSQL.

```sh
./gradlew test
```

Для отдельного запуска с локальной БД выполните следующие команды. Дождитесь готовности PostgreSQL перед запуском приложения.

```sh
docker run --name transfer-db -d -p 127.0.0.1:5432:5432 -e POSTGRES_DB=transfers -e POSTGRES_PASSWORD=postgres postgres:17-alpine
./gradlew bootRun
```

Для существующей БД задайте DB_URL, DB_USER и DB_PASSWORD. При запуске Liquibase применит миграции. Приложение без HTTP-сервера завершится после инициализации. Примеры вызова TransferService есть в TransferIntegrationTest.
