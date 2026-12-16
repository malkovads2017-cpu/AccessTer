package com.example.passcontrol.ui

import com.example.passcontrol.data.repository.PassRepository
import com.example.passcontrol.domain.model.PassInput
import com.example.passcontrol.domain.model.PassRequest
import com.example.passcontrol.domain.model.PassStatus
import com.example.passcontrol.domain.model.UserRole
import com.example.passcontrol.domain.model.VerificationResult
import com.example.passcontrol.domain.service.CreatePassResult
import com.example.passcontrol.domain.service.PassApplicationService
import com.example.passcontrol.domain.validator.PassValidator
import java.time.LocalDateTime

enum class AppScreen {
    ROLE_SELECT,
    EMPLOYEE_LIST,
    CREATE_FORM,
    PASS_QR_CARD,
    GUARD_SCANNER,
    GUARD_HISTORY
}

data class EmployeeUiState(
    val screen: AppScreen = AppScreen.ROLE_SELECT,
    val role: UserRole? = null,
    val passes: List<PassRequest> = emptyList(),
    val selectedPass: PassRequest? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val statusFilter: PassStatus? = null
)

/**
 * Презентер пользовательского интерфейса (день 9).
 * Изолирует навигацию, проверку полей формы и вызов бизнес-логики от Android View.
 */
class PassControlPresenter(
    private val service: PassApplicationService,
    private val repository: PassRepository,
    private val validator: PassValidator
) {
    var state = EmployeeUiState()
        private set

    fun selectRole(role: UserRole) {
        state = when (role) {
            UserRole.EMPLOYEE -> state.copy(
                role = role,
                screen = AppScreen.EMPLOYEE_LIST,
                passes = repository.listPasses(state.statusFilter)
            )
            UserRole.GUARD -> state.copy(
                role = role,
                screen = AppScreen.GUARD_SCANNER
            )
        }
    }

    fun openCreateForm() {
        state = state.copy(screen = AppScreen.CREATE_FORM, fieldErrors = emptyMap())
    }

    fun openPassCard(passId: String): Boolean {
        val pass = repository.getPassById(passId) ?: return false
        state = state.copy(screen = AppScreen.PASS_QR_CARD, selectedPass = pass)
        return true
    }

    fun back() {
        state = when (state.screen) {
            AppScreen.CREATE_FORM, AppScreen.PASS_QR_CARD -> state.copy(
                screen = AppScreen.EMPLOYEE_LIST,
                selectedPass = null,
                passes = repository.listPasses(state.statusFilter)
            )
            AppScreen.GUARD_HISTORY -> state.copy(screen = AppScreen.GUARD_SCANNER)
            AppScreen.EMPLOYEE_LIST, AppScreen.GUARD_SCANNER -> state.copy(
                screen = AppScreen.ROLE_SELECT,
                role = null
            )
            AppScreen.ROLE_SELECT -> state
        }
    }

    fun checkForm(input: PassInput, now: LocalDateTime = LocalDateTime.now()): Map<String, String> {
        val errors = validator.validate(input, now.toLocalDate())
        state = state.copy(fieldErrors = errors)
        return errors
    }

    fun canSubmit(input: PassInput, now: LocalDateTime = LocalDateTime.now()): Boolean {
        return checkForm(input, now).isEmpty()
    }

    fun submitPass(input: PassInput, now: LocalDateTime = LocalDateTime.now()): CreatePassResult {
        val res = service.createPass(input, now)
        state = if (res.ok && res.pass != null) {
            state.copy(
                screen = AppScreen.PASS_QR_CARD,
                selectedPass = res.pass,
                fieldErrors = emptyMap(),
                passes = repository.listPasses(state.statusFilter)
            )
        } else {
            state.copy(fieldErrors = res.fieldErrors)
        }
        return res
    }

    fun cancelSelectedPass(): Boolean {
        val current = state.selectedPass ?: return false
        val ok = repository.cancelPass(current.id)
        if (ok) {
            val updated = repository.getPassById(current.id)
            state = state.copy(
                selectedPass = updated,
                passes = repository.listPasses(state.statusFilter)
            )
        }
        return ok
    }

    fun scanQr(rawQr: String, guardName: String, now: LocalDateTime = LocalDateTime.now()): VerificationResult {
        return service.verifyQrAtGate(rawQr, guardName, now)
    }

    fun confirmEntry(passId: String, guardName: String, now: LocalDateTime = LocalDateTime.now()): Boolean {
        return service.confirmVisitorEntry(passId, guardName, now)
    }
}
