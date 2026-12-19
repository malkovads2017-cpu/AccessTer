package ru.college.propusk.domain.check

import ru.college.propusk.domain.PassNumber
import ru.college.propusk.domain.model.GateAction
import ru.college.propusk.domain.model.Pass
import ru.college.propusk.domain.model.PassStatus
import ru.college.propusk.domain.qr.QrCodec
import ru.college.propusk.domain.qr.QrDecodeResult
import java.time.Clock
import java.time.LocalDate

/** Поиск пропуска, которого достаточно для проверки на посту. */
interface PassLookup {
    suspend fun findById(id: Long): Pass?
}

enum class DenyReason(val message: String) {
    EMPTY_INPUT("Введите номер пропуска или отсканируйте QR-код"),
    MALFORMED("Код не является пропуском предприятия"),
    FORGED("Подпись QR-кода не совпадает, код мог быть подделан"),
    NOT_FOUND("Пропуск не найден в базе"),
    CANCELLED("Пропуск аннулирован"),
    COMPLETED("Пропуск уже использован"),
    NOT_STARTED("Срок действия пропуска ещё не начался"),
    EXPIRED("Срок действия пропуска истёк")
}

sealed interface CheckResult {
    data class Allowed(val pass: Pass, val action: GateAction) : CheckResult
    data class Denied(val reason: DenyReason, val pass: Pass?) : CheckResult
}

/** Проверка работает без сети: все данные берутся из локальной базы. */
class PassVerifier(
    private val lookup: PassLookup,
    private val codec: QrCodec,
    private val clock: Clock
) {

    suspend fun checkQr(text: String): CheckResult =
        when (val decoded = codec.decode(text)) {
            QrDecodeResult.Malformed -> CheckResult.Denied(DenyReason.MALFORMED, null)
            QrDecodeResult.BadSignature -> CheckResult.Denied(DenyReason.FORGED, null)
            is QrDecodeResult.Valid -> {
                val pass = lookup.findById(decoded.passId)
                when {
                    pass == null -> CheckResult.Denied(DenyReason.NOT_FOUND, null)
                    pass.token != decoded.token -> CheckResult.Denied(DenyReason.FORGED, pass)
                    else -> evaluate(pass)
                }
            }
        }

    suspend fun checkManual(input: String): CheckResult {
        val text = input.trim()
        if (text.isEmpty()) return CheckResult.Denied(DenyReason.EMPTY_INPUT, null)
        if (text.startsWith(QrCodec.PREFIX)) return checkQr(text)
        val parsed = PassNumber.parse(text) ?: return CheckResult.Denied(DenyReason.NOT_FOUND, null)
        val pass = lookup.findById(parsed.id)
        if (pass == null || (parsed.full != null && parsed.full != pass.number)) {
            return CheckResult.Denied(DenyReason.NOT_FOUND, null)
        }
        return evaluate(pass)
    }

    fun evaluate(pass: Pass): CheckResult {
        val today = LocalDate.now(clock)
        return when (pass.status) {
            PassStatus.CANCELLED -> CheckResult.Denied(DenyReason.CANCELLED, pass)
            PassStatus.COMPLETED -> CheckResult.Denied(DenyReason.COMPLETED, pass)
            // Выпустить посетителя нужно даже после окончания срока.
            PassStatus.INSIDE -> CheckResult.Allowed(pass, GateAction.EXIT)
            PassStatus.ACTIVE, PassStatus.EXPIRED -> when {
                today.isBefore(pass.validFrom) -> CheckResult.Denied(DenyReason.NOT_STARTED, pass)
                today.isAfter(pass.validTo) -> CheckResult.Denied(DenyReason.EXPIRED, pass)
                else -> CheckResult.Allowed(pass, GateAction.ENTRY)
            }
        }
    }

    companion object {
        /** Статус после отметки на посту. */
        fun statusAfter(action: GateAction, pass: Pass, today: LocalDate): PassStatus = when (action) {
            GateAction.ENTRY -> PassStatus.INSIDE
            GateAction.EXIT -> if (today.isBefore(pass.validTo)) PassStatus.ACTIVE else PassStatus.COMPLETED
        }
    }
}
