package ru.college.propusk.data

import ru.college.propusk.data.db.PassEntity
import ru.college.propusk.data.db.PassEventEntity
import ru.college.propusk.data.db.UserEntity
import ru.college.propusk.domain.model.DocumentType
import ru.college.propusk.domain.model.EventType
import ru.college.propusk.domain.model.Pass
import ru.college.propusk.domain.model.PassData
import ru.college.propusk.domain.model.PassEvent
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.domain.model.Role
import ru.college.propusk.domain.model.User
import java.time.LocalDate

private inline fun <reified T : Enum<T>> enumOr(name: String, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default

fun UserEntity.toDomain() = User(
    id = id,
    login = login,
    fullName = fullName,
    role = enumOr(role, Role.EMPLOYEE)
)

fun PassEntity.toDomain() = Pass(
    id = id,
    number = number,
    lastName = lastName,
    firstName = firstName,
    middleName = middleName,
    documentType = enumOr(documentType, DocumentType.PASSPORT_RF),
    documentNumber = documentNumber,
    organization = organization,
    purpose = purpose,
    vehicleNumber = vehicleNumber,
    validFrom = LocalDate.ofEpochDay(validFrom),
    validTo = LocalDate.ofEpochDay(validTo),
    status = enumOr(status, PassStatus.CANCELLED),
    token = token,
    ownerId = ownerId,
    ownerName = ownerName,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun PassEventEntity.toDomain() = PassEvent(
    id = id,
    passId = passId,
    passNumber = passNumber,
    type = enumOr(type, EventType.EDITED),
    userName = userName,
    timestamp = timestamp,
    comment = comment
)

fun buildSearchText(number: String, data: PassData): String =
    listOf(number, data.lastName, data.firstName, data.middleName, data.organization, data.vehicleNumber)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .lowercase()

fun PassEntity.withData(data: PassData): PassEntity = copy(
    lastName = data.lastName,
    firstName = data.firstName,
    middleName = data.middleName,
    documentType = data.documentType.name,
    documentNumber = data.documentNumber,
    organization = data.organization,
    purpose = data.purpose,
    vehicleNumber = data.vehicleNumber,
    validFrom = data.validFrom.toEpochDay(),
    validTo = data.validTo.toEpochDay(),
    searchText = buildSearchText(number, data)
)
