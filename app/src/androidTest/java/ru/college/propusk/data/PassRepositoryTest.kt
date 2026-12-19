package ru.college.propusk.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.college.propusk.data.db.AppDatabase
import ru.college.propusk.domain.model.AccessDeniedException
import ru.college.propusk.domain.model.DocumentType
import ru.college.propusk.domain.model.EventType
import ru.college.propusk.domain.model.GateAction
import ru.college.propusk.domain.model.PassData
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.domain.model.Role
import ru.college.propusk.domain.model.User
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class PassRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: RoomPassRepository
    private val clock = Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 10)
    private val employee = User(1, "sotrudnik", "Сотрудник", Role.EMPLOYEE)
    private val other = User(2, "sotrudnik2", "Другой", Role.EMPLOYEE)
    private val guard = User(3, "ohrana", "Охрана", Role.GUARD)

    private fun data(lastName: String = "Орлова", to: LocalDate = today) = PassData(
        lastName = lastName, firstName = "Мария", middleName = "",
        documentType = DocumentType.PASSPORT_RF, documentNumber = "4510123456",
        organization = "АО \"Сервис\"", purpose = "Обслуживание", vehicleNumber = "",
        validFrom = today, validTo = to
    )

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), AppDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = RoomPassRepository(db, clock)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun create_assignsNumberTokenAndEvent() = runTest {
        val pass = repository.create(data(), employee)
        assertEquals("П-2026-00001", pass.number)
        assertEquals(32, pass.token.length)
        assertEquals(PassStatus.ACTIVE, pass.status)
        val events = repository.observeEvents(pass.id).first()
        assertEquals(listOf(EventType.CREATED), events.map { it.type })
    }

    @Test
    fun search_ignoresCaseForCyrillic_andFiltersByOwner() = runTest {
        repository.create(data("Орлова"), employee)
        repository.create(data("Белов"), other)
        assertEquals(1, repository.observePasses(employee.id, "ОРЛ").first().size)
        assertEquals(0, repository.observePasses(employee.id, "белов").first().size)
        assertEquals(2, repository.observePasses(null, "").first().size)
    }

    @Test
    fun gate_entryThenExit_closesOneDayPass() = runTest {
        val pass = repository.create(data(), employee)
        assertEquals(PassStatus.INSIDE, repository.registerGate(pass.id, GateAction.ENTRY, guard))
        assertEquals(PassStatus.COMPLETED, repository.registerGate(pass.id, GateAction.EXIT, guard))
        val types = repository.observeEvents(pass.id).first().map { it.type }
        assertTrue(types.containsAll(listOf(EventType.ENTRY, EventType.EXIT)))
    }

    @Test
    fun gate_exitKeepsMultiDayPassActive() = runTest {
        val pass = repository.create(data(to = today.plusDays(2)), employee)
        repository.registerGate(pass.id, GateAction.ENTRY, guard)
        assertEquals(PassStatus.ACTIVE, repository.registerGate(pass.id, GateAction.EXIT, guard))
    }

    @Test(expected = AccessDeniedException::class)
    fun guard_cannotCreate() = runTest {
        repository.create(data(), guard)
    }

    @Test(expected = AccessDeniedException::class)
    fun employee_cannotEditForeignPass() = runTest {
        val pass = repository.create(data(), employee)
        repository.update(pass.id, data("Петрова"), other)
    }

    @Test
    fun cancelThenDelete_removesPass_butKeepsJournal() = runTest {
        val pass = repository.create(data(), employee)
        repository.cancel(pass.id, employee)
        assertEquals(PassStatus.CANCELLED, repository.findById(pass.id)?.status)
        repository.delete(pass.id, employee)
        assertNull(repository.findById(pass.id))
        val journal = repository.observeJournal(10).first().map { it.type }
        assertEquals(listOf(EventType.DELETED, EventType.CANCELLED, EventType.CREATED), journal)
    }
}
