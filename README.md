# Тестирование Spring Boot от модульных тестов до E2E

Что будет, если удалить `strip()` из сервиса, который должен убирать пробелы по краям названия задачи? С одной настройкой Mockito все 11 быстрых проверок пройдут. С другой JUnit покажет лишние пробелы в полученной строке.

В этом проекте можно воспроизвести оба результата, а затем проследить, как та же задача проходит через Spring MVC, Hibernate и PostgreSQL. В конце отдельный HTTP-клиент создаёт задачу и читает её по адресу из заголовка `Location`.

## Быстрый старт

Для первого прогона достаточно JDK 21, Maven и доступа к Maven Central. Команды рассчитаны на Bash или Zsh.

```bash
git clone https://github.com/vlzov/spring-boot-testing-guide.git
cd spring-boot-testing-guide
mvn test
```

Ожидаемый результат – `Tests run: 11, Failures: 0, Errors: 0, Skipped: 0`. База данных и Docker на этом этапе не нужны.

## Архитектура приложения

![Путь запроса от клиента до PostgreSQL и роли компонентов в каждом тесте](docs/images/spring-architecture.png)

В модульном тесте мы вызываем настоящий `TaskService` и подменяем репозиторий. В MVC-срезе проверяем контроллер, поэтому роль сервиса берёт на себя мок.

## Как заставить тест пропустить ошибку

Начните с чистой копии проекта. В основной ветке сервис и тест уже исправны.

1. В [TaskService.java](src/main/java/example/tasks/TaskService.java) замените `new Task(title.strip())` на `new Task(title)`.
2. Выполните `mvn test`. Упадёт `stripsTitleBeforeSaving`. В отчёте будет видно, что сервис сохранил пробелы.
3. В [TaskServiceTest.java](src/test/java/example/tasks/TaskServiceTest.java) замените только метод `stripsTitleBeforeSaving` вместе с аннотацией на [слабый вариант теста](weak-test.txt).
4. Снова выполните `mvn test`. Все 11 проверок пройдут, хотя ошибка в сервисе осталась.

Слабый тест настраивает репозиторий так, что тот всегда возвращает готовое название. Исправленная версия возвращает аргумент `save` и отдельно проверяет, какую строку сервис передал на запись.

Чтобы отменить эксперимент, выполните команду ниже. Она сбросит все незакоммиченные правки в этих двух файлах рабочей копии.

```bash
git restore -- src/main/java/example/tasks/TaskService.java src/test/java/example/tasks/TaskServiceTest.java
```

## Что проверяет каждый набор

![Пирамида тестирования с примерами модульных, интеграционных и сквозных проверок](docs/images/testing-pyramid.png)

| Набор | Что может пойти не так | Запуск |
| --- | --- | --- |
| [TaskServiceTest](src/test/java/example/tasks/TaskServiceTest.java) – 9 проверок | Сервис сохранил пробелы, перепутал границу длины или неверно обработал отсутствующую задачу | `mvn test` |
| [TaskControllerTest](src/test/java/example/tasks/TaskControllerTest.java) – 2 проверки | Контроллер вернул неверный JSON или пропустил пустое название в сервис | `mvn test` |
| [TaskRepositoryIT](src/test/java/example/tasks/TaskRepositoryIT.java) – 2 проверки | Сущность неверно читается из PostgreSQL или база принимает строку из пробелов | `mvn verify` |
| [TaskApplicationIT](src/test/java/example/tasks/TaskApplicationIT.java) – 2 проверки | После создания задачу нельзя прочитать или отклонённый запрос оставил запись | `mvn verify` |
| [TaskApiE2E](src/test/java/example/tasks/TaskApiE2E.java) – 2 проверки | Собранный JAR не отвечает по HTTP или клиент не может пройти путь от создания до чтения | `mvn -Dtest=TaskApiE2E test` |

Maven Surefire запускает классы `*Test`, Failsafe – `*IT`. Команда `mvn verify` включает обе группы, всего 15 проверок. Отчёты лежат в `target/surefire-reports` и `target/failsafe-reports`.

## Интеграционные тесты с PostgreSQL 16

### Через Testcontainers

Запустите Docker и выполните в новом терминале из корня проекта следующую команду.

```bash
mvn verify
```

При первом запуске Testcontainers загрузит образ `postgres:16.6-alpine`. За подключение отвечает [PostgresTestConfig](src/test/java/example/tasks/PostgresTestConfig.java). Flyway применяет [миграцию](src/main/resources/db/migration/V1__create_tasks.sql), а Hibernate сверяет схему с моделью.

### Через локальную PostgreSQL

**Используйте отдельную одноразовую базу.** Перед каждым тестом `TaskApplicationIT` удаляет все записи из таблицы `tasks`. Не запускайте несколько прогонов одновременно на одной схеме.

Создайте пустую базу `tasks_test` с владельцем `tasks` или подставьте свои параметры. Следующая команда запросит пароль без вывода на экран.

```bash
export SPRING_PROFILES_ACTIVE=localpg
export SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:5432/tasks_test
export SPRING_DATASOURCE_USERNAME=tasks
read -rs SPRING_DATASOURCE_PASSWORD
export SPRING_DATASOURCE_PASSWORD
mvn verify
```

Профиль `localpg` отключает контейнер. Для возврата к Testcontainers откройте новый терминал без этих переменных.

## Сквозная проверка по HTTP

Для запуска JAR нужна отдельная работающая PostgreSQL. Контейнером из `mvn verify` управляет тестовый контекст, поэтому после завершения Maven он уже недоступен. Настройте переменные подключения из раздела про локальную БД. Если JAR ещё не собран, выполните `mvn package`.

В первом терминале запустите приложение.

```bash
java -jar target/tasks-1.0.jar --server.address=127.0.0.1 --server.port=8080
```

Во втором терминале перейдите в корень проекта. JUnit 5 запустит два теста, которые отправляют HTTP-запросы через REST Assured. Им не нужен доступ к базе или контексту Spring. Суффикс `E2E` исключает класс из стандартных наборов `*Test` и `*IT`, поэтому указываем его явно.

```bash
mvn -Dtest=TaskApiE2E test
```

По умолчанию клиент обращается к `http://127.0.0.1:8080`. Если приложение слушает другой порт, укажите его в переменной окружения.

```bash
TASKS_BASE_URL=http://127.0.0.1:18492 mvn -Dtest=TaskApiE2E test
```

Перед запуском тестов Awaitility до 60 секунд ждёт ответа `404` на `GET /tasks/0`. В одноразовой базе идентификаторы начинаются с единицы.

- `createsAndReadsTask` отправляет название с пробелами, проверяет статус `201`, тип ответа, идентификатор, название и заголовок `Location`. Затем читает задачу по полученному адресу и сравнивает оба JSON-ответа.
- `rejectsBlankTitle` отправляет три пробела и ожидает `400`.

При успехе Maven выведет `Tests run: 2, Failures: 0, Errors: 0, Skipped: 0`. В сумме с `mvn verify` это 17 проверок. Сквозной прогон оставляет одну задачу в БД. После эксперимента остановите приложение сочетанием Ctrl+C и удалите одноразовую базу.
