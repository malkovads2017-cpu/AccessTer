package ru.college.propusk.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.college.propusk.data.db.AppDatabase
import ru.college.propusk.data.db.UserEntity
import ru.college.propusk.domain.auth.PinHasher
import ru.college.propusk.domain.model.DocumentType
import ru.college.propusk.domain.model.GateAction
import ru.college.propusk.domain.model.PassData
import ru.college.propusk.domain.model.Role
import java.time.Clock
import java.time.LocalDate

/**
 * Тестовые учётные записи и заявки для первого запуска.
 * Все данные вымышленные, реальные сведения о посетителях не используются.
 */
class DemoDataSeeder(
    private val db: AppDatabase,
    private val clock: Clock
) {
    private val mutex = Mutex()

    @Volatile
    private var checked = false

    data class TestUser(val login: String, val pin: String, val fullName: String, val role: Role)

    suspend fun ensureSeeded() {
        if (checked) return
        mutex.withLock {
            if (checked) return
            if (db.userDao().count() == 0) seed()
            checked = true
        }
    }

    private suspend fun seed() {
        val users = withContext(Dispatchers.Default) {
            TEST_USERS.map { u ->
                val salt = PinHasher.newSalt()
                UserEntity(
                    login = u.login,
                    fullName = u.fullName,
                    role = u.role.name,
                    pinHash = PinHasher.hash(u.pin, salt),
                    salt = salt
                )
            }
        }
        val repository = RoomPassRepository(db, clock)
        val today = LocalDate.now(clock)
        db.withTransaction {
            db.userDao().insertAll(users)
            val employee = db.userDao().findByLogin("sotrudnik")!!.toDomain()
            val employee2 = db.userDao().findByLogin("sotrudnik2")!!.toDomain()
            val guard = db.userDao().findByLogin("ohrana")!!.toDomain()

            repository.create(
                demo("Кузнецов", "Андрей", "Павлович", "4510123456", "ООО \"Поставщик-Тест\"",
                    "Поставка комплектующих на склад № 2", "А123ВС77", today, today),
                employee
            )
            repository.create(
                demo("Орлова", "Мария", "Игоревна", "4612654321", "АО \"Сервис-Лифт\"",
                    "Плановое обслуживание лифтов корпуса Б", "", today.plusDays(1), today.plusDays(3)),
                employee
            )
            val inside = repository.create(
                demo("Белов", "Сергей", "Николаевич", "4009111222", "ООО \"Монтаж-Тест\"",
                    "Монтаж вентиляции в цехе № 3", "", today, today.plusDays(2)),
                employee
            )
            repository.registerGate(inside.id, GateAction.ENTRY, guard)
            repository.create(
                demo("Ковалёва", "Анна", "Сергеевна", "4511333444", "Частное лицо",
                    "Собеседование в отделе кадров", "", today.minusDays(2), today.minusDays(2)),
                employee
            )
            val cancelled = repository.create(
                demo("Зайцев", "Игорь", "Олегович", "4610555666", "ООО \"Клининг-Тест\"",
                    "Уборка административного корпуса", "", today.plusDays(2), today.plusDays(2)),
                employee
            )
            repository.cancel(cancelled.id, employee)
            repository.create(
                demo("Фролов", "Дмитрий", "", "4513777888", "АО \"Энергоаудит\"",
                    "Обследование трансформаторной подстанции", "", today, today.plusDays(1)),
                employee2
            )
        }
    }

    private fun demo(
        last: String, first: String, middle: String, doc: String, org: String,
        purpose: String, plate: String, from: LocalDate, to: LocalDate
    ) = PassData(
        lastName = last, firstName = first, middleName = middle,
        documentType = DocumentType.PASSPORT_RF, documentNumber = doc,
        organization = org, purpose = purpose, vehicleNumber = plate,
        validFrom = from, validTo = to
    )

    companion object {
        val TEST_USERS = listOf(
            TestUser("sotrudnik", "1111", "Сотрудник отдела снабжения (тест)", Role.EMPLOYEE),
            TestUser("sotrudnik2", "3333", "Сотрудник энергослужбы (тест)", Role.EMPLOYEE),
            TestUser("ohrana", "2222", "Пост охраны КПП-1 (тест)", Role.GUARD)
        )
    }
}
