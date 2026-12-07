# Архитектура приложения (день 4)

## 1. Архитектурный подход
Используется разделение на три логических слоя: UI, бизнес-логика и данные. Для Android-интерфейса применяется Jetpack Compose, для хранения — Room поверх SQLite.

| Слой | Компоненты | Назначение |
|---|---|---|
| UI | Compose Screens, ViewModel | Формы, список заявок, карточка пропуска, экран сканирования и история |
| Бизнес-логика | PassService, ValidationService, QrService | Создание заявки, проверка правил, обработка результата сканирования |
| Данные | Room DAO, Entity, Repository | Сохранение заявок и истории проверок |

## 2. Структура пакетов
```text
ru.practice.passcontrol/
  data/
    local/ PassDatabase.kt, PassDao.kt
    model/ PassEntity.kt, CheckLogEntity.kt
    repository/ PassRepository.kt
  domain/
    PassService.kt
    PassValidator.kt
    PassStatus.kt
  ui/
    navigation/
    screens/
      HomeScreen.kt
      CreatePassScreen.kt
      PassListScreen.kt
      PassDetailsScreen.kt
      ScannerScreen.kt
      HistoryScreen.kt
    theme/
  MainActivity.kt
```

## 3. Основные компоненты
- **MainActivity** — точка входа приложения.
- **CreatePassScreen** — форма создания заявки.
- **PassListScreen** — список оформленных заявок.
- **PassDetailsScreen** — сведения о посетителе, сроке и QR-коде.
- **ScannerScreen** — получение QR-строки с камеры.
- **PassRepository** — единая точка доступа к локальным данным.
- **PassService** — проверка срока действия и статуса.
- **PassDao** — операции Room с таблицами пропусков и журнала проверок.

## 4. Диаграмма классов
```mermaid
classDiagram
    class PassEntity {
      +String id
      +String visitorName
      +String organization
      +String invitedBy
      +String purpose
      +Long validFrom
      +Long validUntil
      +String status
    }
    class CheckLogEntity {
      +Long id
      +String passId
      +Long checkedAt
      +String result
    }
    class PassRepository {
      +createPass()
      +getPassById()
      +getAllPasses()
      +updateStatus()
      +addCheckLog()
      +getHistory()
    }
    class PassService {
      +validatePass()
      +checkPass()
    }
    PassRepository --> PassEntity
    PassRepository --> CheckLogEntity
    PassService --> PassRepository
```

## 5. Обоснование решений
- Room предоставляет типизированный доступ к SQLite и проверку SQL-запросов на этапе компиляции.
- QR-код хранит только UUID, поэтому персональные данные не раскрываются при простом чтении кода.
- Проверка выполняется по локальной базе, что позволяет демонстрировать офлайн-сценарий.
- ViewModel отделяет состояние экрана от UI и упрощает тестирование.
- В производственной версии проверка должна учитывать синхронизацию, отзыв пропусков и защиту от подделки QR-кодов.
