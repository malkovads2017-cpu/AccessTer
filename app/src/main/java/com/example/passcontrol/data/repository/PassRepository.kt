package com.example.passcontrol.data.repository

import com.example.passcontrol.data.local.CheckLogEntity
import com.example.passcontrol.data.local.PassDao
import com.example.passcontrol.data.local.PassEntity
import com.example.passcontrol.domain.model.CheckLog
import com.example.passcontrol.domain.model.PassRequest
import com.example.passcontrol.domain.model.PassStatus
import com.example.passcontrol.domain.model.RejectReason

interface PassRepository {
    fun createPass(pass: PassRequest)
    fun getPassById(id: String): PassRequest?
    fun listPasses(statusFilter: PassStatus? = null): List<PassRequest>
    fun cancelPass(id: String): Boolean
    fun markExpired(id: String): Boolean
    fun confirmEntry(id: String, checkedAt: String, guardName: String): Boolean
    fun logDeniedCheck(passId: String?, checkedAt: String, guardName: String, reason: RejectReason)
    fun listCheckLogs(): List<CheckLog>
}

class RoomPassRepository(
    private val dao: PassDao
) : PassRepository {

    override fun createPass(pass: PassRequest) {
        dao.insertPass(pass.toEntity())
    }

    override fun getPassById(id: String): PassRequest? {
        return dao.getPassById(id)?.toDomain()
    }

    override fun listPasses(statusFilter: PassStatus?): List<PassRequest> {
        val rows = if (statusFilter == null) dao.getAllPasses() else dao.getPassesByStatus(statusFilter.name)
        return rows.map { it.toDomain() }
    }

    override fun cancelPass(id: String): Boolean {
        return dao.transitionActiveStatus(id, PassStatus.CANCELLED.name) == 1
    }

    override fun markExpired(id: String): Boolean {
        return dao.transitionActiveStatus(id, PassStatus.EXPIRED.name) == 1
    }

    override fun confirmEntry(id: String, checkedAt: String, guardName: String): Boolean {
        return dao.confirmEntryAtomic(id, checkedAt, guardName)
    }

    override fun logDeniedCheck(passId: String?, checkedAt: String, guardName: String, reason: RejectReason) {
        val safeFk = if (passId != null && dao.getPassById(passId) != null) passId else null
        dao.insertCheckLog(
            CheckLogEntity(
                passId = safeFk,
                checkedAt = checkedAt,
                guardName = guardName,
                resultStatus = "DENIED",
                rejectReason = reason.name
            )
        )
    }

    override fun listCheckLogs(): List<CheckLog> {
        return dao.getAllCheckLogs().map { entity ->
            CheckLog(
                id = entity.id,
                passId = entity.passId,
                checkedAt = entity.checkedAt,
                guardName = entity.guardName,
                allowed = entity.resultStatus == "ALLOWED",
                rejectReason = entity.rejectReason?.let { runCatching { RejectReason.valueOf(it) }.getOrNull() }
            )
        }
    }

    private fun PassRequest.toEntity() = PassEntity(
        id = id,
        visitorName = visitorName,
        docLast4 = docLast4,
        purpose = purpose,
        hostEmployee = hostEmployee,
        visitDate = visitDateIso,
        timeFrom = timeFrom,
        timeTo = timeTo,
        status = status.name,
        qrPayload = qrPayload,
        createdAt = createdAt
    )

    private fun PassEntity.toDomain() = PassRequest(
        id = id,
        visitorName = visitorName,
        docLast4 = docLast4,
        purpose = purpose,
        hostEmployee = hostEmployee,
        visitDateIso = visitDate,
        timeFrom = timeFrom,
        timeTo = timeTo,
        status = PassStatus.valueOf(status),
        qrPayload = qrPayload,
        createdAt = createdAt
    )
}
