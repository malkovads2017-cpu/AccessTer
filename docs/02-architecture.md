# Архитектура приложения

## 1. Слои

Приложение построено по схеме MVVM с тремя слоями. Зависимости направлены сверху вниз:
интерфейс знает о ViewModel, ViewModel о репозиториях и доменных классах, доменный слой ни от кого не зависит.

```
┌──────────────────────────── UI (Jetpack Compose) ─────────────────────────────┐
│ LoginScreen  PassListScreen  PassEditScreen  PassDetailScreen  CheckScreen      │
│ JournalScreen                                    AppNavHost (Navigation Compose)│
├──────────────────────────────── ViewModel ─────────────────────────────────────┤
│ LoginViewModel PassListViewModel PassEditViewModel PassDetailViewModel          │
│ CheckViewModel JournalViewModel          состояние экрана: StateFlow<UiState>    │
├────────────────────────── Domain (чистый Kotlin) ──────────────────────────────┤
│ PassValidator  AccessPolicy  PassVerifier  QrCodec  QrMatrixFactory            │
│ PinHasher  LoginPolicy  PassNumber   модели: Pass, PassData, User, PassEvent    │
├────────────────────────────────── Data ────────────────────────────────────────┤
│ RoomPassRepository  AuthRepository  SessionManager  DemoDataSeeder             │
│ AppDatabase (Room) → UserDao, PassDao, PassEventDao → SQLite propusk.db         │
└────────────────────────────────────────────────────────────────────────────────┘
```

Доменный слой не использует Android API, поэтому его классы покрыты обычными JUnit-тестами на JVM.
Объекты создаёт `AppContainer` (ручное внедрение зависимостей): для приложения из шести экранов
Hilt добавил бы время сборки, а выигрыша не дал бы.

## 2. Основные компоненты

| Компонент | Ответственность |
|---|---|
| PassValidator | проверяет форму, нормализует ФИО, номер документа и госномер, возвращает ошибки по полям |
| AccessPolicy | права ролей; вызывается интерфейсом (скрыть кнопки) и репозиторием (запретить запись) |
| QrCodec | формирует строку QR `PRP1:<id>:<token>:<подпись>` и проверяет подпись HMAC-SHA256 |
| QrMatrixFactory | строит матрицу QR-кода через ZXing (уровень коррекции M) |
| PassVerifier | решает, пускать ли посетителя: статус, даты, подлинность кода; определяет действие (вход или выход) |
| RoomPassRepository | CRUD заявок, смена статусов в транзакции, запись событий в журнал |
| AuthRepository | вход по PIN, счётчик ошибок и блокировка |
| DemoDataSeeder | тестовые учётные записи и заявки при первом запуске |

## 3. Модель данных (ER)

```
users                         passes                               pass_events
─────────────────            ───────────────────────────          ─────────────────────
id PK                1 ──< * owner_id                     1 ──< * pass_id (nullable)
login UNIQUE                  id PK                                id PK
full_name                     number                               pass_number
role (EMPLOYEE|GUARD)         last_name, first_name, middle_name   type
pin_hash, salt                document_type, document_number       user_id, user_name
failed_attempts               organization, purpose                timestamp
locked_until                  vehicle_number                       comment
                              valid_from, valid_to (epochDay)
                              status
                              token UNIQUE
                              owner_name
                              search_text
                              created_at, updated_at
```

Решения по модели:
- даты срока хранятся числом дней от 01.01.1970 (`LocalDate.toEpochDay`), время событий в миллисекундах;
- `search_text` хранит поля поиска в нижнем регистре: оператор LIKE в SQLite не приводит кириллицу к одному регистру;
- у журнала нет внешнего ключа на `passes`: после удаления заявки запись о ней остаётся;
- индексы: `token` (уникальный), `owner_id`, `valid_from`, `pass_events.pass_id`, `pass_events.timestamp`;
- схема Room экспортируется в `app/schemas` для будущих миграций.

## 4. Сценарии (диаграммы последовательности)

### 4.1 Оформление пропуска
```
Сотрудник → PassEditScreen: заполняет форму, "Оформить пропуск"
PassEditScreen → PassEditViewModel: save()
PassEditViewModel → PassValidator: validate(form, today)
  [ошибки] PassEditViewModel → PassEditScreen: errors по полям
  [ок] PassEditViewModel → RoomPassRepository: create(data, user)
RoomPassRepository → AccessPolicy: canCreate(user)
RoomPassRepository → PassDao: insert, update(number) ; PassEventDao: insert(CREATED)  [одна транзакция]
PassEditViewModel → AppNavHost: savedId → карточка пропуска с QR-кодом
```

### 4.2 Проверка на посту по QR-коду
```
Охранник → CheckScreen: "Сканировать QR-код"
CheckScreen → ScanContract (zxing-android-embedded): камера
ScanContract → CheckViewModel: checkScanned(text)
CheckViewModel → PassVerifier: checkQr(text)
PassVerifier → QrCodec: decode(text)  [подпись, формат]
PassVerifier → PassLookup: findById(id) ; сверка токена, статуса и дат
  [Denied] CheckViewModel → RoomPassRepository: logDenied ; экран: красная карточка с причиной
  [Allowed] экран: зелёная карточка, кнопка "Отметить вход/выход"
Охранник → CheckViewModel: confirm() → RoomPassRepository.registerGate → новый статус + событие
```

### 4.3 Вход в приложение
```
Пользователь → LoginViewModel: submit()
LoginViewModel → AuthRepository: login(login, pin)
AuthRepository → DemoDataSeeder: ensureSeeded()
AuthRepository → UserDao: findByLogin ; LoginPolicy.isLocked ; PinHasher.verify
  [ошибка] UserDao.updateLock(attempts, lockedUntil)
  [успех] SessionManager.start(user) → AppNavHost переходит на список
```

## 5. Обработка ошибок

| Ситуация | Поведение |
|---|---|
| неверные данные формы | текст ошибки под полем, сохранение не выполняется |
| ошибка базы при загрузке списка | экран с текстом ошибки вместо списка |
| ошибка записи (нет прав, нет заявки, неверный статус) | Snackbar с причиной, данные не меняются |
| камеры нет | сообщение и ручной ввод номера |
| сканирование отменено | сообщение "Сканирование отменено" |
| QR чужой или изменённый | отказ "Подпись QR-кода не совпадает" и запись в журнал |
| сеанс потерян (процесс перезапущен) | переход на экран входа |

## 6. Точки интеграции

Внешних систем в версии 1.0 нет. Для будущей синхронизации с сервером бюро пропусков
подготовлен интерфейс `PassRepository`: вторую реализацию (REST-клиент) можно подставить
в `AppContainer`, не трогая экраны. Формат QR-кода версионирован префиксом `PRP1:`.
