package com.example.passcontrol.domain.service

import com.example.passcontrol.data.repository.PassRepository
import com.example.passcontrol.domain.model.PassInput
import com.example.passcontrol.domain.model.PassRequest
import com.example.passcontrol.domain.model.PassStatus
import com.example.passcontrol.domain.model.RejectReason
import com.example.passcontrol.domain.model.VerificationResult
import com.example.passcontrol.domain.validator.PassValidator
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

data class CreatePassResult(
    val ok: Boolean,
    val message: String,
    val pass: PassRequest? = null,
    val fieldErrors: Map<String, String> = emptyMap()
)

/**
 * Прикладной сервис управления заявками и проверками на КПП (день 8).
 */
class PassApplicationService(
    private val repository: PassRepository,
    private val validator: PassValidator,
    private val qrService: QrPassService
) {
    fun createPass(input: PassInput, now: LocalDateTime = LocalDateTime.now()): CreatePassResult {
        val errors = validator.validate(input, now.toLocalDate())
        if (errors.isNotEmpty()) {
            return CreatePassResult(
                ok = false,
                message = "Исправьте отмеченные поля",
                fieldErrors = errors
            )
        }

        val datePart = now.format(DateTimeFormatter.BASIC_ISO_DATE)
        val suffix = UUID.randomUUID().toString().take(4).uppercase()
        val id = "PS-$datePart-$suffix"

        val draft = PassRequest(
            id = id,
            visitorName = input.visitorName.trim(),
            docLast4 = input.docLast4.trim(),
            purpose = input.purpose.trim(),
            hostEmployee = input.hostEmployee.trim(),
            visitDateIso = validator.toIsoDate(input.visitDate),
            timeFrom = input.timeFrom.trim(),
            timeTo = input.timeTo.trim(),
            status = PassStatus.ACTIVE,
            createdAt = now.toString()
        )
        val signedPayload = qrService.encodePayload(draft)
        val readyPass = draft.copy(qrPayload = signedPayload)

        return try {
            repository.createPass(readyPass)
            CreatePassResult(ok = true, message = "Пропуск оформлен", pass = readyPass)
        } catch (e: Exception) {
            CreatePassResult(ok = false, message = "Ошибка сохранения данных в локальное хранилище")
        }
    }

    fun verifyQrAtGate(
        rawQr: String,
        guardName: String,
        now: LocalDateTime = LocalDateTime.now()
    ): VerificationResult {
        val parsed = qrService.parsePayload(rawQr)
        val stored = parsed?.let { repository.getPassById(it.passId) }
        val result = qrService.evaluateAccess(rawQr, stored, now)

        if (result is VerificationResult.Denied) {
            if (result.reason == RejectReason.EXPIRED && stored?.status == PassStatus.ACTIVE) {
                repository.markExpired(stored.id)
            }
            repository.logDeniedCheck(result.passId, now.toString(), guardName, result.reason)
        }
        return result
    }

    fun confirmVisitorEntry(
        passId: String,
        guardName: String,
        now: LocalDateTime = LocalDateTime.now()
    ): Boolean {
        return repository.confirmEntry(passId, now.toString(), guardName)
    }
}
