package ru.college.propusk.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.college.propusk.data.PassRepository
import ru.college.propusk.data.SessionManager
import ru.college.propusk.domain.access.AccessPolicy
import ru.college.propusk.domain.check.CheckResult
import ru.college.propusk.domain.check.PassVerifier
import ru.college.propusk.domain.model.GateAction
import ru.college.propusk.domain.model.Pass
import ru.college.propusk.domain.model.PassEvent
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.domain.model.User
import ru.college.propusk.domain.qr.QrCodec
import ru.college.propusk.ui.userMessage
import java.time.Clock
import java.time.LocalDate

data class PassDetailUiState(
    val loading: Boolean = true,
    val pass: Pass? = null,
    val events: List<PassEvent> = emptyList(),
    val user: User? = null,
    val today: LocalDate = LocalDate.now(),
    val qrContent: String? = null,
    val canEdit: Boolean = false,
    val canCancel: Boolean = false,
    val canDelete: Boolean = false,
    val canCheck: Boolean = false,
    val error: String? = null
)

class PassDetailViewModel(
    private val passId: Long,
    private val repository: PassRepository,
    private val session: SessionManager,
    private val verifier: PassVerifier,
    private val codec: QrCodec,
    private val clock: Clock
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    val state: StateFlow<PassDetailUiState> =
        combine(repository.observePass(passId), repository.observeEvents(passId), session.user) { pass, events, user ->
            val today = LocalDate.now(clock)
            when {
                user == null -> PassDetailUiState(loading = false, error = "Сеанс завершён")
                pass == null -> PassDetailUiState(loading = false, user = user, error = "Пропуск не найден или удалён")
                !AccessPolicy.canView(user, pass) -> PassDetailUiState(
                    loading = false, user = user, error = "Нет доступа к чужой заявке"
                )
                else -> {
                    val status = pass.statusOn(today)
                    PassDetailUiState(
                        loading = false,
                        pass = pass,
                        events = events,
                        user = user,
                        today = today,
                        qrContent = if (status == PassStatus.ACTIVE || status == PassStatus.INSIDE) {
                            codec.encode(pass.id, pass.token)
                        } else null,
                        canEdit = AccessPolicy.canEdit(user, pass, today),
                        canCancel = AccessPolicy.canCancel(user, pass, today),
                        canDelete = AccessPolicy.canDelete(user, pass, today),
                        canCheck = AccessPolicy.canCheck(user)
                    )
                }
            }
        }
            .catch { e -> emit(PassDetailUiState(loading = false, error = e.userMessage("Ошибка чтения базы"))) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PassDetailUiState())

    fun cancelPass() = runAction("Пропуск не аннулирован") { user ->
        repository.cancel(passId, user)
        _message.value = "Пропуск аннулирован"
    }

    fun deletePass() = runAction("Заявка не удалена") { user ->
        repository.delete(passId, user)
        _deleted.value = true
    }

    /** Отметка на посту прямо из карточки, если охранник открыл её из списка. */
    fun registerGate() = runAction("Отметка не выполнена") { user ->
        val pass = state.value.pass ?: return@runAction
        when (val result = verifier.evaluate(pass)) {
            is CheckResult.Allowed -> {
                repository.registerGate(pass.id, result.action, user)
                _message.value = if (result.action == GateAction.ENTRY) "Вход отмечен" else "Выход отмечен"
            }
            is CheckResult.Denied -> {
                repository.logDenied(pass, result.reason.message, user)
                _message.value = "Отказ: ${result.reason.message}"
            }
        }
    }

    fun messageShown() {
        _message.value = null
    }

    private fun runAction(errorPrefix: String, block: suspend (User) -> Unit) {
        viewModelScope.launch {
            try {
                block(session.requireUser())
            } catch (e: Exception) {
                _message.value = e.userMessage(errorPrefix)
            }
        }
    }
}
