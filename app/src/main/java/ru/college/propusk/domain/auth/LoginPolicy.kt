package ru.college.propusk.domain.auth

/** Блокировка входа после серии неверных PIN-кодов. */
object LoginPolicy {

    const val MAX_ATTEMPTS = 5
    const val LOCK_MILLIS = 5 * 60 * 1000L

    data class State(val failedAttempts: Int, val lockedUntil: Long)

    fun isLocked(lockedUntil: Long, now: Long): Boolean = lockedUntil > now

    fun minutesLeft(lockedUntil: Long, now: Long): Long {
        val millis = (lockedUntil - now).coerceAtLeast(0)
        return (millis + 59_999) / 60_000
    }

    fun afterFailure(failedAttempts: Int, now: Long): State {
        val attempts = failedAttempts + 1
        return if (attempts >= MAX_ATTEMPTS) State(0, now + LOCK_MILLIS) else State(attempts, 0)
    }

    fun afterSuccess(): State = State(0, 0)
}
