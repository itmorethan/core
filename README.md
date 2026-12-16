# Основной сервис

## Описание

Основной бэкенд платформы. Отвечает за учетные записи, компании и команды, вакансии и отклики, контесты
и банк задач, оценку кандидатов HR, назначение интервью и аналитику. Решения кандидатов передаются на проверку
в [runner](https://github.com/itmorethan/runner) через очередь в Redis, комнаты интервью обслуживает
[livecoding](https://github.com/itmorethan/livecoding).

### Структура

| Путь                              | Содержание                                                  |
|-----------------------------------|-------------------------------------------------------------|
| `src/main/kotlin/ru/ifmo/se/api`  | Исходный код сервиса                                        |
| `src/main/resources/db/changelog` | Миграции Liquibase, применяются при запуске                 |
| `db/scripts`                      | Скрипты удаления, очистки и заполнения БД тестовыми данными |
| `db/schema`                       | Концептуальная, логическая и физическая модели БД           |
| `doc/openapi`, `doc/asyncapi`     | Спецификации API                                            |
| `doc/postman`                     | Коллекции для API-вызовов Postman                           |
| `deployment`                      | Docker Compose для кластера PostgreSQL                      |

## Локальный запуск

### Требования

- JDK 21 или новее
- Docker с Docker Compose
- Библиотека [common](https://github.com/itmorethan/common), которая подключается одним из двух способов
  через `~/.gradle/gradle.properties`:
  - опубликованная версия из GitHub Packages, для нее нужен классический токен GitHub с правом `read:packages`:

    ```properties
    gpr.user=<логин GitHub>
    gpr.key=<токен>
    ```

  - локальные исходники, для них указывается путь к копии репозитория:

    ```properties
    common.path=/path/to/itmo-team-common
    ```

### Запуск

```shell
./gradlew bootRun --args='--spring.profiles.active=local'
```

В IntelliJ IDEA для этого есть конфигурация `Local Run`.

С профилем `local` Spring сам поднимает контейнеры из `docker-compose.local.yml` и останавливает их
после завершения работы. Liquibase применяет миграции при старте.

| Сервис   | Адрес                                       | Назначение               |
|----------|---------------------------------------------|--------------------------|
| API      | localhost:8080                              | Сервис                   |
| postgres | localhost:5432 (`dev`, `postgres/postgres`) | База данных с `pg_cron`  |
| redis    | localhost:6379                              | Очереди, кэш, блокировки |
| garage   | localhost:3900 (S3 API)                     | Хранилище файлов         |
| mailpit  | localhost:1025 (SMTP)                       | Перехват исходящих писем |

Необязательные переменные окружения:

| Переменная                                      | Назначение                                              |
|-------------------------------------------------|---------------------------------------------------------|
| `GEMINI_API_KEY`                                | Проверка решений на ИИ, без ключа проверка пропускается |
| `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID` | Доступ к Gemini через Cloudflare AI Gateway             |
| `GITHUB_TOKEN`                                  | Сбор метрик сотрудников из GitHub                       |

### Тестовые данные

Скрипты из `db/scripts` выполняются целиком в одной сессии:

```shell
psql -h localhost -U postgres -d dev -f db/scripts/generate_data.sql
```

| Скрипт                          | Действие                                   |
|---------------------------------|--------------------------------------------|
| `generate_data.sql`             | Заполнить БД случайными данными            |
| `generate_live_coding_data.sql` | Создать интервью для проверки лайв-кодинга |
| `truncate.sql`                  | Очистить все таблицы                       |
| `drop.sql`                      | Удалить все таблицы                        |

### Документация API

Спецификации собираются в HTML в `build/openapi` и `build/asyncapi`.
В IntelliJ IDEA для этого есть конфигурация `Bundle API Docs`.

```shell
npx --yes -p @redocly/cli@2.74.0 -c "redocly bundle doc/openapi/openapi.yaml -o build/openapi/openapi.yaml && redocly build-docs build/openapi/openapi.yaml -o build/openapi/index.html"
npx --yes -p @asyncapi/cli@6.3.1 -c "asyncapi generate fromTemplate doc/asyncapi/asyncapi.yaml @asyncapi/html-template@3.5.6 -o build/asyncapi -p singleFile=true --force-write"
```

## Команды

| Команда                                                     | Действие               |
|-------------------------------------------------------------|------------------------|
| `./gradlew bootRun --args='--spring.profiles.active=local'` | локальный запуск       |
| `./gradlew build`                                           | сборка, линтер и тесты |
| `./gradlew ktlintCheck`                                     | проверить стиль кода   |
| `./gradlew ktlintFormat`                                    | исправить стиль кода   |
| `./gradlew bootJar`                                         | собрать fat JAR        |
