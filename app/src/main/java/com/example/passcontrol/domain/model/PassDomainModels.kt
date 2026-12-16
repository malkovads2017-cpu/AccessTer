package com.example.passcontrol.domain.model

enum class UserRole {
    EMPLOYEE, // Сотрудник (оформление и просмотр заявок)
    GUARD     // Охрана КПП (проверка QR и фиксация прохода)
}

enum class PassStatus {
    ACTIVE,    // Активен, ожидает прохода
    USED,      // Использован (повторный проход запрещён)
    EXPIRED,   // Истёк срок действия
    CANCELLED  // Отменён сотрудником
}

enum class RejectReason(val message: String) {
    MALFORMED_QR("Некорректный формат QR-кода"),
    INVALID_SIGNATURE("Подпись QR-кода недействительна"),
    ALREADY_USED("Пропуск уже был использован ранее"),
    CANCELLED("Пропуск отменён инициатором"),
    EXPIRED("Срок действия пропуска истёк"),
    NOT_YET_VALID("Время визита ещё не наступило")
}

data class PassInput(
    val visitorName: String,
    val docLast4: String,
    val purpose: String,
    val hostEmployee: String,
    val visitDate: String, // ДД.ММ.ГГГГ
    val timeFrom: String,  // ЧЧ:ММ
    val timeTo: String     // ЧЧ:ММ
)

data class PassRequest(
    val id: String,
    val visitorName: String,
    val docLast4: String,
    val purpose: String,
    val hostEmployee: String,
    val visitDateIso: String, // YYYY-MM-DD
    val timeFrom: String,
    val timeTo: String,
    val status: PassStatus = PassStatus.ACTIVE,
    val qrPayload: String = "",
    val createdAt: String = ""
)

data class CheckLog(
    val id: Long = 0,
    val passId: String?,
    val checkedAt: String,
    val guardName: String,
    val allowed: Boolean,
    val rejectReason: RejectReason? = null
)

sealed class VerificationResult {
    data class Allowed(
        val passId: String,
        val visitorName: String,
        val docLast4: String,
        val purpose: String,
        val hostEmployee: String,
        val timeWindow: String,
        val offlineVerified: Boolean
    ) : VerificationResult()

    data class Denied(
        val passId: String?,
        val reason: RejectReason,
        val details: String = reason.message
    ) : VerificationResult()
}
