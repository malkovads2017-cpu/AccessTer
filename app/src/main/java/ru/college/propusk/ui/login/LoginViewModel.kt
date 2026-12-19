package ru.college.propusk.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.college.propusk.data.AuthRepository
import ru.college.propusk.data.LoginResult
import ru.college.propusk.data.SessionManager

data class LoginUiState(
    val login: String = "",
    val pin: String = "",
    val error: String? = null,
    val loading: Boolean = false
)

class LoginViewModel(
    private val auth: AuthRepository,
    private val session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onLoginChange(value: String) {
        _state.update { it.copy(login = value.take(32), error = null) }
    }

    fun onPinChange(value: String) {
        if (value.length <= 8 && value.all { it.isDigit() }) {
            _state.update { it.copy(pin = value, error = null) }
        }
    }

    fun submit() {
        val current = _state.value
        if (current.loading) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val result = try {
                auth.login(current.login, current.pin)
            } catch (e: Exception) {
                null
            }
            when (result) {
                is LoginResult.Success -> {
                    _state.value = LoginUiState()
                    session.start(result.user)
                }
                is LoginResult.WrongCredentials -> _state.update {
                    it.copy(
                        loading = false,
                        pin = "",
                        error = "Неверный логин или PIN-код. Осталось попыток: ${result.attemptsLeft}"
                    )
                }
                is LoginResult.Locked -> _state.update {
                    it.copy(
                        loading = false,
                        pin = "",
                        error = "Вход заблокирован после 5 ошибок. Повторите через ${result.minutesLeft} мин."
                    )
                }
                LoginResult.EmptyFields -> _state.update {
                    it.copy(loading = false, error = "Введите логин и PIN-код")
                }
                null -> _state.update {
                    it.copy(loading = false, error = "Ошибка чтения базы данных. Повторите попытку")
                }
            }
        }
    }
}
