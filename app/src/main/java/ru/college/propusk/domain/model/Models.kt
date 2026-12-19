package ru.college.propusk.domain.model

import java.time.LocalDate

enum class Role(val title: String) {
    EMPLOYEE("Сотрудник"),
    GUARD("Охрана")
}

data class User(
    val id: Long,
    val login: String,
    val fullName: String,
    val role: Role
)

enum class DocumentType(val title: String) {
    PASSPORT_RF("Паспорт РФ"),
    DRIVER_LICENSE("Водительское удостоверение"),
    FOREIGN_PASSPORT("Паспорт иностранного гражданина")
}

/**
 * EXPIRED в базе не хранится: его вычисляет [Pass.statusOn],
 * когда у действующего пропуска закончился срок.
 */
enum class PassStatus(val title: String) {
    ACTIVE("Действует"),
    INSIDE("На территории"),
    COMPLETED("Завершён"),
    CANCELLED("Аннулирован"),
    EXPIRED("Срок истёк")
}

data class Pass(
    val id: Long,
    val number: String,
    val lastName: String,
    val firstName: String,
    val middleName: String,
    val documentType: DocumentType,
    val documentNumber: String,
    val organization: String,
    val purpose: String,
    val vehicleNumber: String,
    val validFrom: LocalDate,
    val validTo: LocalDate,
    val status: PassStatus,
    val token: String,
    val ownerId: Long,
    val ownerName: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    val visitorName: String
        get() = listOf(lastName, firstName, middleName)
            .filter { it.isNotBlank() }
            .joinToString(" ")

    fun statusOn(date: LocalDate): PassStatus =
        if (status == PassStatus.ACTIVE && date.isAfter(validTo)) PassStatus.EXPIRED else status
}

/** Проверенные данные заявки, которые можно сохранять. */
data class PassData(
    val lastName: String,
    val firstName: String,
    val middleName: String,
    val documentType: DocumentType,
    val documentNumber: String,
    val organization: String,
    val purpose: String,
    val vehicleNumber: String,
    val validFrom: LocalDate,
    val validTo: LocalDate
)

enum class EventType(val title: String) {
    CREATED("Заявка создана"),
    EDITED("Заявка изменена"),
    CANCELLED("Пропуск аннулирован"),
    DELETED("Заявка удалена"),
    ENTRY("Вход на территорию"),
    EXIT("Выход с территории"),
    DENIED("Отказ в проходе")
}

data class PassEvent(
    val id: Long,
    val passId: Long?,
    val passNumber: String,
    val type: EventType,
    val userName: String,
    val timestamp: Long,
    val comment: String
)

enum class GateAction { ENTRY, EXIT }
