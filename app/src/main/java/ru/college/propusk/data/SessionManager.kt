package ru.college.propusk.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.college.propusk.domain.model.AccessDeniedException
import ru.college.propusk.domain.model.User

/** Текущий пользователь. Сессия живёт до выхода или закрытия процесса. */
class SessionManager {
    private val current = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = current.asStateFlow()

    fun start(user: User) {
        current.value = user
    }

    fun end() {
        current.value = null
    }

    fun requireUser(): User =
        current.value ?: throw AccessDeniedException("Сеанс завершён, войдите заново")
}
