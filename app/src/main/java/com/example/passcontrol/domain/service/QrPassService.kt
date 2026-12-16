package com.example.passcontrol.domain.service

import com.example.passcontrol.domain.model.PassRequest
import com.example.passcontrol.domain.model.PassStatus
import com.example.passcontrol.domain.model.RejectReason
import com.example.passcontrol.domain.model.VerificationResult
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Сервис формирования и криптографической проверки QR-кодов пропусков (дни 7–8).
 * Обеспечивает офлайн-проверку на КПП по подписи HMAC-SHA256.
 */
class QrPassService(
    private val secretKey: String
) {
    companion object {
        const val PREFIX = "PASSV1"
    }

    data class ParsedQr(
        val passId: String,
        val visitorName: String,
        val docLast4: String,
        val visitDateIso: String,
        val timeFrom: String,
        val timeTo: String,
        val signature: String
    )

    fun encodePayload(pass: PassRequest): String {
        val unsigned = listOf(
            PREFIX,
            pass.id,
            pass.visitorName.trim(),
            pass.docLast4.trim(),
            pass.visitDateIso,
            "${pass.timeFrom}-${pass.timeTo}"
        ).joinToString("|")
        val sig = computeHmacHex(unsigned).take(16)
        return "$unsigned|$sig"
    }

    fun parsePayload(rawQr: String): ParsedQr? {
        val parts = rawQr.trim().split("|")
        if (parts.size != 7 || parts[0] != PREFIX) return null
        val times = parts[5].split("-")
        if (times.size != 2) return null
        return ParsedQr(
            passId = parts[1],
            visitorName = parts[2],
            docLast4 = parts[3],
            visitDateIso = parts[4],
            timeFrom = times[0],
            timeTo = times[1],
            signature = parts[6]
        )
    }

    fun verifySignature(rawQr: String): Boolean {
        val parsed = parsePayload(rawQr) ?: return false
        val unsigned = listOf(
            PREFIX,
            parsed.passId,
            parsed.visitorName,
            parsed.docLast4,
            parsed.visitDateIso,
            "${parsed.timeFrom}-${parsed.timeTo}"
        ).joinToString("|")
        val expectedSig = computeHmacHex(unsigned).take(16)
        return constantTimeEquals(expectedSig, parsed.signature)
    }

    /**
     * Полная оценка права прохода по QR-коду с учётом локальной БД (если запись есть)
     * или в полностью автономном офлайн-режиме (по подписи и времени визита).
     */
    fun evaluateAccess(
        rawQr: String,
        storedPass: PassRequest?,
        now: LocalDateTime = LocalDateTime.now()
    ): VerificationResult {
        val parsed = parsePayload(rawQr)
            ?: return VerificationResult.Denied(null, RejectReason.MALFORMED_QR)

        if (!verifySignature(rawQr)) {
            return VerificationResult.Denied(parsed.passId, RejectReason.INVALID_SIGNATURE)
        }

        if (storedPass != null) {
            when (storedPass.status) {
                PassStatus.USED -> return VerificationResult.Denied(parsed.passId, RejectReason.ALREADY_USED)
                PassStatus.CANCELLED -> return VerificationResult.Denied(parsed.passId, RejectReason.CANCELLED)
                PassStatus.EXPIRED -> return VerificationResult.Denied(parsed.passId, RejectReason.EXPIRED)
                PassStatus.ACTIVE -> Unit
            }
        }

        val visitDate = runCatching { LocalDate.parse(parsed.visitDateIso) }.getOrNull()
            ?: return VerificationResult.Denied(parsed.passId, RejectReason.MALFORMED_QR)
        val start = runCatching { LocalTime.parse(parsed.timeFrom) }.getOrNull()
            ?: return VerificationResult.Denied(parsed.passId, RejectReason.MALFORMED_QR)
        val end = runCatching { LocalTime.parse(parsed.timeTo) }.getOrNull()
            ?: return VerificationResult.Denied(parsed.passId, RejectReason.MALFORMED_QR)

        val validFrom = LocalDateTime.of(visitDate, start)
        val validTo = LocalDateTime.of(visitDate, end)

        if (now.isBefore(validFrom)) {
            return VerificationResult.Denied(parsed.passId, RejectReason.NOT_YET_VALID)
        }
        if (now.isAfter(validTo)) {
            return VerificationResult.Denied(parsed.passId, RejectReason.EXPIRED)
        }

        return VerificationResult.Allowed(
            passId = parsed.passId,
            visitorName = storedPass?.visitorName ?: parsed.visitorName,
            docLast4 = storedPass?.docLast4 ?: parsed.docLast4,
            purpose = storedPass?.purpose ?: "Визит по QR-пропуску",
            hostEmployee = storedPass?.hostEmployee ?: "Подтверждено подписью КПП",
            timeWindow = "${parsed.visitDateIso} ${parsed.timeFrom}–${parsed.timeTo}",
            offlineVerified = (storedPass == null)
        )
    }

    private fun computeHmacHex(data: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        val keySpec = SecretKeySpec(secretKey.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        mac.init(keySpec)
        return mac.doFinal(data.toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
