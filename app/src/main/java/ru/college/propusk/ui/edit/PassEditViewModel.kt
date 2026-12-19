package ru.college.propusk.ui.edit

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
import ru.college.propusk.domain.validation.Field
import ru.college.propusk.domain.validation.PassForm
import ru.college.propusk.domain.validation.PassValidator
import ru.college.propusk.domain.validation.ValidationResult
import ru.college.propusk.ui.userMessage
import java.time.Clock
import java.time.LocalDate

data class PassEditUiState(
    val isNew: Boolean = true,
    val loading: Boolean = false,
    val form: PassForm = PassForm(),
    val errors: Map<Field, String> = emptyMap(),
    val saving: Boolean = false,
    val message: String? = null,
    val blocked: String? = null,
    val savedId: Long? = null
)

class PassEditViewModel(
    private val passId: Long?,
    private val repository: PassRepository,
    private val session: SessionManager,
    private val clock: Clock
) : ViewModel() {

    private val _state = MutableStateFlow(PassEditUiState(isNew = passId == null))
    val state: StateFlow<PassEditUiState> = _state.asStateFlow()

    init {
        if (passId == null) {
            val today = PassValidator.formatDate(LocalDate.now(clock))
            _state.update { it.copy(form = PassForm(validFrom = today, validTo = today)) }
        } else {
            load(passId)
        }
    }

    private fun load(id: Long) {
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            try {
                val user = session.requireUser()
                val pass = repository.findById(id)
                when {
                    pass == null -> _state.update { it.copy(loading = false, blocked = "Заявка не найдена") }
                    !AccessPolicy.canEdit(user, pass, LocalDate.now(clock)) -> _state.update {
                        it.copy(loading = false, blocked = "Эту заявку нельзя изменить: пропуск уже использован, аннулирован или принадлежит другому сотруднику")
                    }
                    else -> _state.update {
                        it.copy(
                            loading = false,
                            form = PassForm(
                                lastName = pass.lastName,
                                firstName = pass.firstName,
                                middleName = pass.middleName,
                                documentType = pass.documentType,
                                documentNumber = pass.documentNumber,
                                organization = pass.organization,
                                purpose = pass.purpose,
                                vehicleNumber = pass.vehicleNumber,
                                validFrom = PassValidator.formatDate(pass.validFrom),
                                validTo = PassValidator.formatDate(pass.validTo)
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, blocked = e.userMessage("Не удалось открыть заявку")) }
            }
        }
    }

    fun edit(field: Field?, transform: (PassForm) -> PassForm) {
        _state.update {
            it.copy(form = transform(it.form), errors = if (field == null) it.errors else it.errors - field)
        }
    }

    fun save() {
        val current = _state.value
        if (current.saving) return
        val result = PassValidator.validate(current.form, LocalDate.now(clock))
        if (result is ValidationResult.Invalid) {
            _state.update { it.copy(errors = result.errors, message = "Проверьте выделенные поля") }
            return
        }
        val data = (result as ValidationResult.Valid).data
        _state.update { it.copy(saving = true, errors = emptyMap()) }
        viewModelScope.launch {
            try {
                val user = session.requireUser()
                val saved = if (passId == null) repository.create(data, user) else repository.update(passId, data, user)
                _state.update { it.copy(saving = false, savedId = saved.id) }
            } catch (e: Exception) {
                _state.update { it.copy(saving = false, message = e.userMessage("Заявка не сохранена")) }
            }
        }
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }
}
