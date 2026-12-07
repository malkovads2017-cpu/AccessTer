# Модель данных (день 4)

Хранилище прототипа — локальная база SQLite, доступ к которой выполняется через Room.

## 1. Сущности
- **Pass** — заявка и сведения о пропуске.
- **CheckLog** — запись о каждой попытке проверки QR-кода.

## 2. ER-диаграмма
```mermaid
erDiagram
    PASS ||--o{ CHECK_LOG : "проверяется"

    PASS {
      TEXT id PK
      TEXT visitor_name
      TEXT organization
      TEXT invited_by
      TEXT purpose
      INTEGER valid_from
      INTEGER valid_until
      TEXT status
      INTEGER created_at
    }
    CHECK_LOG {
      INTEGER id PK
      TEXT pass_id FK
      INTEGER checked_at
      TEXT result
    }
```

## 3. Описание таблицы Pass

| Поле | Тип | Ограничения | Описание |
|---|---|---|---|
| id | TEXT | PRIMARY KEY | UUID пропуска |
| visitor_name | TEXT | NOT NULL | ФИО посетителя |
| organization | TEXT | NULL | Организация посетителя |
| invited_by | TEXT | NOT NULL | Приглашающий сотрудник |
| purpose | TEXT | NOT NULL | Цель визита |
| valid_from | INTEGER | NOT NULL | Начало действия, Unix time |
| valid_until | INTEGER | NOT NULL | Окончание действия, Unix time |
| status | TEXT | NOT NULL | CREATED / APPROVED / USED / CANCELLED / EXPIRED |
| created_at | INTEGER | NOT NULL | Дата создания |

## 4. Описание таблицы CheckLog

| Поле | Тип | Ограничения | Описание |
|---|---|---|---|
| id | INTEGER | PRIMARY KEY AUTOINCREMENT | Идентификатор записи |
| pass_id | TEXT | NOT NULL, FK | Проверяемый пропуск |
| checked_at | INTEGER | NOT NULL | Время проверки |
| result | TEXT | NOT NULL | Результат проверки |

Внешний ключ `pass_id` ссылается на `Pass.id`. Для поиска истории создаётся индекс по `pass_id` и `checked_at`.

## 5. Правила целостности
- `visitor_name`, `invited_by` и `purpose` не могут быть пустыми.
- `valid_until` должен быть больше `valid_from`.
- Идентификатор пропуска генерируется как UUID.
- QR-код содержит только UUID.
- История проверки сохраняется отдельно и не заменяет основную запись пропуска.
