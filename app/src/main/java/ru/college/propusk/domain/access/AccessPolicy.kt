package ru.college.propusk.domain.access

import ru.college.propusk.domain.model.AccessDeniedException
import ru.college.propusk.domain.model.Pass
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.domain.model.Role
import ru.college.propusk.domain.model.User
import java.time.LocalDate

/**
 * Права ролей. Интерфейс по ним скрывает кнопки,
 * а репозиторий проверяет их ещё раз перед записью в базу.
 */
object AccessPolicy {

    fun canCreate(user: User): Boolean = user.role == Role.EMPLOYEE

    fun canViewAll(user: User): Boolean = user.role == Role.GUARD

    fun canView(user: User, pass: Pass): Boolean =
        user.role == Role.GUARD || pass.ownerId == user.id

    fun canEdit(user: User, pass: Pass, today: LocalDate): Boolean =
        user.role == Role.EMPLOYEE && pass.ownerId == user.id &&
            pass.statusOn(today) == PassStatus.ACTIVE

    fun canCancel(user: User, pass: Pass, today: LocalDate): Boolean = canEdit(user, pass, today)

    fun canDelete(user: User, pass: Pass, today: LocalDate): Boolean =
        user.role == Role.EMPLOYEE && pass.ownerId == user.id &&
            pass.statusOn(today) in setOf(PassStatus.CANCELLED, PassStatus.COMPLETED, PassStatus.EXPIRED)

    fun canCheck(user: User): Boolean = user.role == Role.GUARD

    fun canViewJournal(user: User): Boolean = user.role == Role.GUARD

    fun require(allowed: Boolean, action: String) {
        if (!allowed) throw AccessDeniedException("Недостаточно прав: $action")
    }
}
