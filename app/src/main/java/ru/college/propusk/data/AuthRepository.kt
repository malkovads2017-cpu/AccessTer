package ru.college.propusk.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.college.propusk.data.db.UserDao
import ru.college.propusk.domain.auth.LoginPolicy
import ru.college.propusk.domain.auth.PinHasher
import ru.college.propusk.domain.model.User
import java.time.Clock

sealed interface LoginResult {
    data class Success(val user: User) : LoginResult
    data class WrongCredentials(val attemptsLeft: Int) : LoginResult
    data class Locked(val minutesLeft: Long) : LoginResult
    data object EmptyFields : LoginResult
}

class AuthRepository(
    private val userDao: UserDao,
    private val seeder: DemoDataSeeder,
    private val clock: Clock
) {

    suspend fun login(login: String, pin: String): LoginResult {
        val name = login.trim().lowercase()
        if (name.isEmpty() || pin.isEmpty()) return LoginResult.EmptyFields
        seeder.ensureSeeded()

        val now = clock.millis()
        // Для неизвестного логина ответ такой же, как для неверного PIN-кода.
        val user = userDao.findByLogin(name)
            ?: return LoginResult.WrongCredentials(LoginPolicy.MAX_ATTEMPTS)
        if (LoginPolicy.isLocked(user.lockedUntil, now)) {
            return LoginResult.Locked(LoginPolicy.minutesLeft(user.lockedUntil, now))
        }

        val ok = withContext(Dispatchers.Default) { PinHasher.verify(pin, user.salt, user.pinHash) }
        if (ok) {
            val state = LoginPolicy.afterSuccess()
            userDao.updateLock(user.id, state.failedAttempts, state.lockedUntil)
            return LoginResult.Success(user.toDomain())
        }
        val state = LoginPolicy.afterFailure(user.failedAttempts, now)
        userDao.updateLock(user.id, state.failedAttempts, state.lockedUntil)
        return if (state.lockedUntil > 0) {
            LoginResult.Locked(LoginPolicy.minutesLeft(state.lockedUntil, now))
        } else {
            LoginResult.WrongCredentials(LoginPolicy.MAX_ATTEMPTS - state.failedAttempts)
        }
    }
}
