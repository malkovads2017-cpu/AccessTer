# Руководство программиста

## 1. Окружение

| Компонент | Версия |
|---|---|
| Android Studio | 2026.2 (подойдёт любая с поддержкой AGP из `gradle/libs.versions.toml`) |
| JDK для Gradle | 17 или 21 |
| Android SDK | Platform 35, Build-Tools 35 |
| Эмуляторы | Pixel 7, API 35 (Android 15), основной; Small Phone, API 26 (Android 8.0, образ Google APIs), для проверки минимальной версии |

Версии библиотек собраны в каталоге `gradle/libs.versions.toml`, сборочные скрипты написаны на Kotlin DSL.

## 2. Сборка и запуск

```bash
./gradlew assembleDebug                 # отладочный APK
./gradlew installDebug                  # установка на подключённое устройство
./gradlew testDebugUnitTest             # модульные тесты (JVM)
./gradlew connectedDebugAndroidTest     # инструментальные тесты на эмуляторе
./gradlew lint                          # статический анализ Android Lint
```

Отчёты тестов: `app/build/reports/tests/testDebugUnitTest/index.html`
и `app/build/reports/androidTests/connected/debug/index.html`.

## 3. Release-сборка и подпись

1. Создайте ключ: **Build → Generate Signed App Bundle / APK → Create new** (файл `.jks` в Git не кладётся).
2. Пропишите параметры ключа в `keystore.properties` или задайте подпись в мастере Android Studio.
3. `./gradlew bundleRelease` собирает AAB для магазина, `assembleRelease` собирает APK.

Перед выпуском задайте свой `qr.secret` в `local.properties`: пропуска, выданные с тестовым ключом,
рабочая сборка не примет.

## 4. Структура пакетов

| Пакет | Содержимое |
|---|---|
| `ru.college.propusk` | `PropuskApp` (Application), `MainActivity` |
| `di` | `AppContainer` создаёт базу, репозитории, кодек QR, проверяющий класс |
| `data` | репозитории, сессия, тестовые данные, преобразование сущностей в модели |
| `data.db` | `AppDatabase`, сущности и DAO Room |
| `domain.model` | модели предметной области и исключения |
| `domain.validation` | `PassValidator`, форма заявки |
| `domain.access` | `AccessPolicy` |
| `domain.check` | `PassVerifier`, причины отказа |
| `domain.qr` | `QrCodec`, `QrMatrixFactory` |
| `domain.auth` | `PinHasher`, `LoginPolicy` |
| `ui.*` | экраны и ViewModel по одному пакету на экран, общие компоненты, тема |

## 5. Как добавить поле в заявку

1. Добавьте колонку в `PassEntity` и поле в `Pass`, `PassData`, `PassForm`.
2. Поднимите `version` в `@Database` и напишите `Migration` (схемы лежат в `app/schemas`).
3. Добавьте правило в `PassValidator` и тест в `PassValidatorTest`.
4. Добавьте поле на `PassEditScreen` и в карточку `PassDetailScreen`.

## 6. Тесты

| Набор | Где | Что проверяет |
|---|---|---|
| PassValidatorTest | test | правила полей и граничные значения дат |
| QrCodecTest | test | подпись и разбор строки QR |
| QrMatrixRoundTripTest | test | сгенерированный QR читается декодером ZXing |
| PassVerifierTest | test | решения на посту и смена статуса |
| AccessPolicyTest | test | права ролей |
| AuthRulesTest | test | хеш PIN и блокировка |
| PassNumberTest | test | формат и разбор номера |
| PassRepositoryTest | androidTest | Room: CRUD, поиск по кириллице, транзакции статусов, права |
| AppFlowTest | androidTest | сквозные сценарии Compose UI на эмуляторе |

Модульные тесты не обращаются к Android API и к сети, время задаётся фиксированными часами `Clock.fixed`.

## 7. Непрерывная интеграция

Файл `.github/workflows/android.yml` запускает `testDebugUnitTest` и `assembleDebug`
при каждом push и pull request в ветку `main`. Инструментальные тесты в CI не запускаются:
для них нужен эмулятор, их гоняют локально перед слиянием.

## 8. Правила работы с Git

- ветки задач: `feature/PP01-<фамилия>-<задача>`, например `feature/PP01-ivanov-qr-check`;
- коммит в конце каждого рабочего дня с сообщением вида `Day 7: CRUD and validation`;
- теги по этапам практики: `stage-1-analysis`, `stage-2-design`, `stage-3-prototype`, `stage-4-tested`, `v1.0.0`;
- `local.properties`, ключи и сборочные каталоги исключены в `.gitignore`.
