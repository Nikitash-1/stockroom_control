# Система управления складом (Stockroom Control)

Учебный проект: веб-приложение для автоматизации работы склада.
Java 17+ / SQLite / встроенный HTTP-сервер / без сторонних веб-фреймворков.

## Требования

- JDK 21 (или новее)
- Maven 3.9+ (или запуск без Maven — см. ниже)

## Структура проекта

```
stockroom_control/
├── pom.xml                          — Maven-конфигурация (Java 21, sqlite-jdbc, exec-plugin)
├── warehouse.db                     — база SQLite (создаётся автоматически при первом запуске)
├── README.md                        — этот файл: гайд по запуску
├── .github/workflows/ci.yml         — CI: сборка и тесты на GitHub Actions
├── diagram/                         — диаграммы UML (use-case, классов)
├── docs/                            — документация проекта
├── src/main/
│   ├── java/com/warehouse/
│   │   ├── App.java                 — точка входа: инициализация БД + запуск сервера
│   │   ├── db/
│   │   │   └── DatabaseConnection.java — подключение к SQLite
│   │   ├── models/                  — сущности: User, Role, Product, Operation,
│   │   │                              PurchaseOrder, PurchaseOrderItem, ChartData
│   │   ├── repositories/            — слой доступа к данным (SQL): UserRepository,
│   │   │                              ProductRepository, OperationRepository, PurchaseOrderRepository
│   │   ├── services/                — бизнес-логика: AuthService, InventoryService, ReportService
│   │   └── web/
│   │       ├── WebServer.java       — HTTP-сервер (JDK) + REST API + раздача статики
│   │       └── JsonUtil.java        — минимальные JSON-утилиты (без библиотек)
│   └── resources/public/            — фронтенд (статика)
│       ├── index.html               — разметка: экран входа + 8 разделов приложения
│       ├── app.js                   — логика: запросы к API, отрисовка, график
│       └── style.css                — оформление
└── src/test/java/com/warehouse/     — автотесты (JUnit 5)
    ├── BaseRepositoryTest.java       — поднимает временную БД для тестов
    ├── services/                     — тесты AuthService, InventoryService, ReportService
    └── web/JsonUtilTest.java         — тесты JSON-утилит
```

## Запуск

Из папки проекта (где лежит `pom.xml`):

```bash
mvn compile exec:java
```

После запуска:

1. Браузер откроется сам на `http://localhost:8080` (или откройте вручную).
2. **Не закрывайте окно консоли** — это и есть сервер. Остановка: `Ctrl+C`.

### Тестовые пользователи

| Логин        | Пароль       | Роль            | Возможности |
|--------------|--------------|-----------------|-------------|
| `admin`      | `admin`      | Администратор   | всё, включая корректировку остатков |
| `kladovshik` | `kladovshik` | Кладовщик       | приход и расход |
| `manager`    | `manager`    | Менеджер        | статистика, заказы на закупку |

### Запуск без Maven

```bash
javac -encoding UTF-8 -cp %USERPROFILE%\.m2\repository\org\xerial\sqlite-jdbc\3.55.0.0\sqlite-jdbc-3.55.0.0.jar -d target\classes src\main\java\com\warehouse\*.java src\main\java\com\warehouse\**\*.java
java -cp "target\classes;src\main\resources;%USERPROFILE%\.m2\repository\org\xerial\sqlite-jdbc\3.55.0.0\sqlite-jdbc-3.55.0.0.jar" com.warehouse.App
```

## Тесты

```bash
mvn test
```

23 теста (JUnit 5) на временной SQLite-базе: авторизация и хеширование паролей,
приход/расход/корректировка (включая ошибку при нехватке товара), отчёты
(дефицит, график, заказы) и JSON-утилиты.

## CI

GitHub Actions (`.github/workflows/ci.yml`) на каждый push и pull request
автоматически запускает сборку и тесты: `mvn test` и `mvn package`.

## Полезное

- **Сброс базы**: удалите файл `warehouse.db` в корне проекта и запустите снова — таблицы и демо-данные (история операций за 7 дней, 2 заказа) создадутся заново.
- **Порт занят**: если сервер уже запущен в другом окне, появится сообщение `ОШИБКА: порт 8080 уже занят`. Закройте старое окно.
