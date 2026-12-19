package ru.college.propusk.ui.check

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.college.propusk.data.PassRepository
import ru.college.propusk.data.SessionManager
import ru.college.propusk.domain.access.AccessPolicy
import ru.college.propusk.domain.check.CheckResult
import ru.college.propusk.domain.check.PassVerifier
import ru.college.propusk.domain.model.GateAction
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.ui.asText
import ru.college.propusk.ui.userMessage

data class CheckUiState(
    val input: String = "",
    val busy: Boolean = false,
    val result: CheckResult? = null,
    val done: String? = null,
    val message: String? = null
)

class CheckViewModel(
    private val verifier: PassVerifier,
    private val repository: PassRepository,
    private val session: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(CheckUiState())
    val state: StateFlow<CheckUiState> = _state.asStateFlow()

    fun onInputChange(value: String) {
        _state.update { it.copy(input = value.take(120)) }
    }

    fun checkScanned(text: String) = check { verifier.checkQr(text) }

    fun checkManual() = check { verifier.checkManual(_state.value.input) }

    private fun check(block: suspend () -> CheckResult) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, result = null, done = null) }
            try {
                val user = session.requireUser()
                AccessPolicy.require(AccessPolicy.canCheck(user), "проверка пропусков")
                val result = block()
                if (result is CheckResult.Denied) {
                    repository.logDenied(result.pass, result.reason.message, user)
                }
                _state.update { it.copy(busy = false, result = result) }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = e.userMessage("Проверка не выполнена")) }
            }
        }
    }

    fun confirm() {
        val allowed = _state.value.result as? CheckResult.Allowed ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                val status = repository.registerGate(allowed.pass.id, allowed.action, session.requireUser())
                val text = when {
                    allowed.action == GateAction.ENTRY -> "Вход отмечен: ${allowed.pass.visitorName}"
                    status == PassStatus.COMPLETED -> "Выход отмечен, пропуск закрыт"
                    else -> "Выход отмечен, пропуск действует до ${allowed.pass.validTo.asText()}"
                }
                _state.value = CheckUiState(done = text)
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = e.userMessage("Отметка не выполнена")) }
            }
        }
    }

    fun reset() {
        _state.value = CheckUiState()
    }

    fun showMessage(text: String) {
        _state.update { it.copy(message = text) }
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }
}
