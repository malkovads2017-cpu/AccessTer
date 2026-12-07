package ru.practice.passcontrol.domain

import ru.practice.passcontrol.data.repository.PassRepository
import java.util.UUID

sealed interface PassCheckResult {
    data class Valid(val visitorName: String) : PassCheckResult
    data object NotFound : PassCheckResult
    data object Cancelled : PassCheckResult
    data object Expired : PassCheckResult
    data object NotApproved : PassCheckResult
}

class PassService(private val repository: PassRepository) {
    suspend fun create(draft: PassDraft, organization: String? = null): String {
        val errors = PassValidator.validate(draft)
        require(errors.isEmpty()) { errors.joinToString("; ") }
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        repository.create(
            ru.practice.passcontrol.data.model.PassEntity(
                id = id,
                visitorName = draft.visitorName.trim(),
                organization = organization?.trim()?.takeIf { it.isNotEmpty() },
                invitedBy = draft.invitedBy.trim(),
                purpose = draft.purpose.trim(),
                validFrom = draft.validFrom,
                validUntil = draft.validUntil,
                status = PassStatus.APPROVED.name,
                createdAt = now
            )
        )
        return id
    }

    suspend fun check(qrValue: String, now: Long = System.currentTimeMillis()): PassCheckResult {
        val pass = repository.find(qrValue.trim())
        val result = when {
            pass == null -> PassCheckResult.NotFound
            pass.status == PassStatus.CANCELLED.name -> PassCheckResult.Cancelled
            pass.status != PassStatus.APPROVED.name -> PassCheckResult.NotApproved
            now < pass.validFrom || now > pass.validUntil -> PassCheckResult.Expired
            else -> PassCheckResult.Valid(pass.visitorName)
        }
        val logResult = when (result) {
            is PassCheckResult.Valid -> "VALID"
            PassCheckResult.NotFound -> "NOT_FOUND"
            PassCheckResult.Cancelled -> "CANCELLED"
            PassCheckResult.Expired -> "EXPIRED"
            PassCheckResult.NotApproved -> "NOT_APPROVED"
        }
        if (pass != null) repository.log(pass.id, logResult)
        return result
    }
}
