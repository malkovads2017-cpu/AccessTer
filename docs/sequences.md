# Диаграммы последовательности (день 4)

## Сценарий 1. Создание заявки и QR-кода
```mermaid
sequenceDiagram
    actor E as Сотрудник
    participant UI as CreatePassScreen
    participant VM as PassViewModel
    participant S as PassService
    participant R as PassRepository
    participant DB as Room
    E->>UI: Заполняет данные посетителя
    UI->>VM: submit(form)
    VM->>S: validateAndCreate(form)
    S->>S: Проверка обязательных полей и дат
    S->>R: savePass(pass)
    R->>DB: INSERT Pass
    DB-->>R: сохранено
    R-->>VM: PassEntity
    VM-->>UI: состояние Success
    UI-->>E: Показывает QR-код
```

## Сценарий 2. Успешная проверка QR-кода
```mermaid
sequenceDiagram
    actor G as Охрана
    participant SC as ScannerScreen
    participant S as PassService
    participant R as PassRepository
    participant DB as Room
    G->>SC: Сканирует QR
    SC->>S: checkPass(qrValue)
    S->>R: findPassById(qrValue)
    R->>DB: SELECT Pass
    DB-->>R: запись пропуска
    R-->>S: PassEntity
    S->>S: Проверка статуса и срока
    S->>R: addCheckLog(result)
    R->>DB: INSERT CheckLog
    S-->>SC: Valid
    SC-->>G: Пропуск действителен
```

## Сценарий 3. Неизвестный или недействительный QR
```mermaid
sequenceDiagram
    actor G as Охрана
    participant SC as ScannerScreen
    participant S as PassService
    participant R as PassRepository
    G->>SC: Сканирует QR
    SC->>S: checkPass(qrValue)
    S->>R: findPassById(qrValue)
    R-->>S: запись отсутствует
    S->>R: addCheckLog(UNKNOWN)
    S-->>SC: Invalid
    SC-->>G: Пропуск не найден
```
