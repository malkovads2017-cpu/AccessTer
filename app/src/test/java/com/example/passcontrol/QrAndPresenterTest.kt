package com.example.passcontrol

import com.example.passcontrol.data.repository.PassRepository
import com.example.passcontrol.domain.model.CheckLog
import com.example.passcontrol.domain.model.PassInput
import com.example.passcontrol.domain.model.PassRequest
import com.example.passcontrol.domain.model.PassStatus
import com.example.passcontrol.domain.model.RejectReason
import com.example.passcontrol.domain.model.UserRole
import com.example.passcontrol.domain.model.VerificationResult
import com.example.passcontrol.domain.service.PassApplicationService
import com.example.passcontrol.domain.service.QrPassService
import com.example.passcontrol.domain.validator.PassValidator
import com.example.passcontrol.ui.AppScreen
import com.example.passcontrol.ui.PassControlPresenter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/**
 * Тесты криптоподписи QR, офлайн-проверки на КПП и презентера UI (дни 8–9).
 */
class QrAndPresenterTest {

    private class InMemoryPassRepository : PassRepository {
        val passes = linkedMapOf<String, PassRequest>()
        val logs = mutableListOf<CheckLog>()

        override fun createPass(pass: PassRequest) {
            passes[pass.id] = pass
        }

        override fun getPassById(id: String): PassRequest? = passes[id]

        override fun listPasses(statusFilter: PassStatus?): List<PassRequest> =
            passes.values.filter { statusFilter == null || it.status == statusFilter }

        override fun cancelPass(id: String): Boolean {
            val p = passes[id] ?: return false
            if (p.status != PassStatus.ACTIVE) return false
            passes[id] = p.copy(status = PassStatus.CANCELLED)
            return true
        }

        override fun markExpired(id: String): Boolean {
            val p = passes[id] ?: return false
            if (p.status != PassStatus.ACTIVE) return false
            passes[id] = p.copy(status = PassStatus.EXPIRED)
            return true
        }

        override fun confirmEntry(id: String, checkedAt: String, guardName: String): Boolean {
            val p = passes[id] ?: return false
            if (p.status != PassStatus.ACTIVE) return false
            passes[id] = p.copy(status = PassStatus.USED)
            logs.add(CheckLog(logs.size + 1L, id, checkedAt, guardName, true, null))
            return true
        }

        override fun logDeniedCheck(passId: String?, checkedAt: String, guardName: String, reason: RejectReason) {
            logs.add(CheckLog(logs.size + 1L, passId, checkedAt, guardName, false, reason))
        }

        override fun listCheckLogs(): List<CheckLog> = logs.toList()
    }

    private val qrService = QrPassService("TEST_HMAC_SECRET_KEY_2026")
    private val validator = PassValidator()
    private val now = LocalDateTime.of(2026, 12, 10, 10, 30)

    private fun sampleInput() = PassInput(
        visitorName = "Сидоров Дмитрий Олегович",
        docLast4 = "9012",
        purpose = "Аудит оборудования",
        hostEmployee = "Козлов А.Н.",
        visitDate = "10.12.2026",
        timeFrom = "10:00",
        timeTo = "12:00"
    )

    @Test
    fun createPass_generatesSignedQr_andVerifiesAtGate() {
        val repo = InMemoryPassRepository()
        val service = PassApplicationService(repo, validator, qrService)

        val created = service.createPass(sampleInput(), now)
        assertTrue(created.ok)
        val pass = created.pass!!
        assertTrue(qrService.verifySignature(pass.qrPayload))

        // Проверка на КПП -> Доступ разрешён
        val check1 = service.verifyQrAtGate(pass.qrPayload, "Охранник №1", now)
        assertTrue(check1 is VerificationResult.Allowed)

        // Подтверждение входа -> статус USED
        assertTrue(service.confirmVisitorEntry(pass.id, "Охранник №1", now))
        assertEquals(PassStatus.USED, repo.getPassById(pass.id)?.status)

        // Повторное сканирование того же QR -> Блокировка
        val check2 = service.verifyQrAtGate(pass.qrPayload, "Охранник №1", now.plusMinutes(5))
        assertTrue(check2 is VerificationResult.Denied)
        assertEquals(RejectReason.ALREADY_USED, (check2 as VerificationResult.Denied).reason)
    }

    @Test
    fun tamperedQrPayload_isRejectedBySignature() {
        val repo = InMemoryPassRepository()
        val service = PassApplicationService(repo, validator, qrService)
        val pass = service.createPass(sampleInput(), now).pass!!

        val tampered = pass.qrPayload.replace("Сидоров", "Иванов")
        val check = service.verifyQrAtGate(tampered, "Охранник №1", now)
        assertTrue(check is VerificationResult.Denied)
        assertEquals(RejectReason.INVALID_SIGNATURE, (check as VerificationResult.Denied).reason)
    }

    @Test
    fun presenter_navigationValidationAndCancellation_workCorrectly() {
        val repo = InMemoryPassRepository()
        val service = PassApplicationService(repo, validator, qrService)
        val presenter = PassControlPresenter(service, repo, validator)

        presenter.selectRole(UserRole.EMPLOYEE)
        assertEquals(AppScreen.EMPLOYEE_LIST, presenter.state.screen)

        presenter.openCreateForm()
        assertEquals(AppScreen.CREATE_FORM, presenter.state.screen)
        assertFalse(presenter.canSubmit(sampleInput().copy(visitorName = ""), now))
        assertTrue(presenter.canSubmit(sampleInput(), now))

        val res = presenter.submitPass(sampleInput(), now)
        assertTrue(res.ok)
        assertEquals(AppScreen.PASS_QR_CARD, presenter.state.screen)

        assertTrue(presenter.cancelSelectedPass())
        assertEquals(PassStatus.CANCELLED, presenter.state.selectedPass?.status)
    }
}
