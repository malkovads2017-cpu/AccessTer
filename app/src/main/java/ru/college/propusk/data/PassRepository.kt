package ru.college.propusk.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.college.propusk.data.db.AppDatabase
import ru.college.propusk.data.db.PassEntity
import ru.college.propusk.data.db.PassEventEntity
import ru.college.propusk.domain.PassNumber
import ru.college.propusk.domain.access.AccessPolicy
import ru.college.propusk.domain.check.PassLookup
import ru.college.propusk.domain.check.PassVerifier
import ru.college.propusk.domain.model.EventType
import ru.college.propusk.domain.model.GateAction
import ru.college.propusk.domain.model.Pass
import ru.college.propusk.domain.model.PassData
import ru.college.propusk.domain.model.PassEvent
import ru.college.propusk.domain.model.PassNotFoundException
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.domain.model.User
import ru.college.propusk.domain.model.WrongStatusException
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

interface PassRepository : PassLookup {
    fun observePasses(ownerId: Long?, query: String): Flow<List<Pass>>
    fun observePass(id: Long): Flow<Pass?>
    fun observeEvents(passId: Long): Flow<List<PassEvent>>
    fun observeJournal(limit: Int): Flow<List<PassEvent>>
    suspend fun create(data: PassData, user: User): Pass
    suspend fun update(id: Long, data: PassData, user: User): Pass
    suspend fun cancel(id: Long, user: User)
    suspend fun delete(id: Long, user: User)
    suspend fun registerGate(id: Long, action: GateAction, user: User): PassStatus
    suspend fun logDenied(pass: Pass?, reason: String, user: User)
}

class RoomPassRepository(
    private val db: AppDatabase,
    private val clock: Clock,
    private val tokenFactory: () -> String = { UUID.randomUUID().toString().replace("-", "") }
) : PassRepository {

    private val passDao = db.passDao()
    private val eventDao = db.eventDao()

    override fun observePasses(ownerId: Long?, query: String): Flow<List<Pass>> =
        passDao.observe(ownerId, query.trim().lowercase()).map { list -> list.map { it.toDomain() } }

    override fun observePass(id: Long): Flow<Pass?> =
        passDao.observeById(id).map { it?.toDomain() }

    override fun observeEvents(passId: Long): Flow<List<PassEvent>> =
        eventDao.observeForPass(passId).map { list -> list.map { it.toDomain() } }

    override fun observeJournal(limit: Int): Flow<List<PassEvent>> =
        eventDao.observeLatest(limit).map { list -> list.map { it.toDomain() } }

    override suspend fun findById(id: Long): Pass? = passDao.findById(id)?.toDomain()

    override suspend fun create(data: PassData, user: User): Pass {
        AccessPolicy.require(AccessPolicy.canCreate(user), "оформление заявок")
        val now = clock.millis()
        return db.withTransaction {
            val draft = PassEntity(
                number = "",
                lastName = "", firstName = "", middleName = "",
                documentType = data.documentType.name, documentNumber = "",
                organization = "", purpose = "", vehicleNumber = "",
                validFrom = 0, validTo = 0,
                status = PassStatus.ACTIVE.name,
                token = tokenFactory(),
                ownerId = user.id,
                ownerName = user.fullName,
                searchText = "",
                createdAt = now,
                updatedAt = now
            )
            val id = passDao.insert(draft)
            val number = PassNumber.format(id, LocalDate.now(clock).year)
            val saved = draft.copy(id = id, number = number).withData(data)
            passDao.update(saved)
            eventDao.insert(event(saved, EventType.CREATED, user, now, ""))
            saved.toDomain()
        }
    }

    override suspend fun update(id: Long, data: PassData, user: User): Pass {
        val now = clock.millis()
        return db.withTransaction {
            val current = passDao.findById(id) ?: throw PassNotFoundException(id)
            AccessPolicy.require(
                AccessPolicy.canEdit(user, current.toDomain(), LocalDate.now(clock)),
                "изменение этой заявки"
            )
            val saved = current.withData(data).copy(updatedAt = now)
            passDao.update(saved)
            eventDao.insert(event(saved, EventType.EDITED, user, now, ""))
            saved.toDomain()
        }
    }

    override suspend fun cancel(id: Long, user: User) {
        val now = clock.millis()
        db.withTransaction {
            val current = passDao.findById(id) ?: throw PassNotFoundException(id)
            AccessPolicy.require(
                AccessPolicy.canCancel(user, current.toDomain(), LocalDate.now(clock)),
                "аннулирование этого пропуска"
            )
            passDao.setStatus(id, PassStatus.CANCELLED.name, now)
            eventDao.insert(event(current, EventType.CANCELLED, user, now, ""))
        }
    }

    override suspend fun delete(id: Long, user: User) {
        val now = clock.millis()
        db.withTransaction {
            val current = passDao.findById(id) ?: throw PassNotFoundException(id)
            AccessPolicy.require(
                AccessPolicy.canDelete(user, current.toDomain(), LocalDate.now(clock)),
                "удаление этой заявки"
            )
            passDao.delete(id)
            eventDao.insert(event(current, EventType.DELETED, user, now, current.lastName))
        }
    }

    override suspend fun registerGate(id: Long, action: GateAction, user: User): PassStatus {
        AccessPolicy.require(AccessPolicy.canCheck(user), "отметка прохода")
        val now = clock.millis()
        val today = LocalDate.now(clock)
        return db.withTransaction {
            val current = passDao.findById(id) ?: throw PassNotFoundException(id)
            val pass = current.toDomain()
            val expected = if (action == GateAction.ENTRY) PassStatus.ACTIVE else PassStatus.INSIDE
            if (pass.status != expected) {
                throw WrongStatusException("Пропуск ${pass.number} уже в статусе \"${pass.status.title}\"")
            }
            if (action == GateAction.ENTRY && (today.isBefore(pass.validFrom) || today.isAfter(pass.validTo))) {
                throw WrongStatusException("Пропуск ${pass.number} сегодня не действует")
            }
            val newStatus = PassVerifier.statusAfter(action, pass, today)
            passDao.setStatus(id, newStatus.name, now)
            val type = if (action == GateAction.ENTRY) EventType.ENTRY else EventType.EXIT
            eventDao.insert(event(current, type, user, now, ""))
            newStatus
        }
    }

    override suspend fun logDenied(pass: Pass?, reason: String, user: User) {
        eventDao.insert(
            PassEventEntity(
                passId = pass?.id,
                passNumber = pass?.number ?: "-",
                type = EventType.DENIED.name,
                userId = user.id,
                userName = user.fullName,
                timestamp = clock.millis(),
                comment = reason
            )
        )
    }

    private fun event(pass: PassEntity, type: EventType, user: User, time: Long, comment: String) =
        PassEventEntity(
            passId = pass.id,
            passNumber = pass.number,
            type = type.name,
            userId = user.id,
            userName = user.fullName,
            timestamp = time,
            comment = comment
        )
}
