package ru.college.propusk

import ru.college.propusk.domain.model.DocumentType
import ru.college.propusk.domain.model.Pass
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.domain.model.Role
import ru.college.propusk.domain.model.User
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

object TestData {
    val today: LocalDate = LocalDate.of(2026, 12, 10)
    val clock: Clock = Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC)

    val employee = User(1, "sotrudnik", "Сотрудник", Role.EMPLOYEE)
    val otherEmployee = User(2, "sotrudnik2", "Другой сотрудник", Role.EMPLOYEE)
    val guard = User(3, "ohrana", "Охрана", Role.GUARD)

    fun pass(
        id: Long = 1,
        status: PassStatus = PassStatus.ACTIVE,
        from: LocalDate = today,
        to: LocalDate = today,
        ownerId: Long = employee.id,
        token: String = "0123456789abcdef0123456789abcdef"
    ) = Pass(
        id = id,
        number = "П-2026-%05d".format(id),
        lastName = "Иванов", firstName = "Пётр", middleName = "",
        documentType = DocumentType.PASSPORT_RF, documentNumber = "4510123456",
        organization = "ООО Тест", purpose = "Поставка", vehicleNumber = "",
        validFrom = from, validTo = to,
        status = status, token = token,
        ownerId = ownerId, ownerName = "Сотрудник",
        createdAt = 0, updatedAt = 0
    )
}
