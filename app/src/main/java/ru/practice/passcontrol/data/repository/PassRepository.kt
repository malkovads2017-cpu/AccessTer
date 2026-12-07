package ru.practice.passcontrol.data.repository

import kotlinx.coroutines.flow.Flow
import ru.practice.passcontrol.data.local.PassDao
import ru.practice.passcontrol.data.model.CheckLogEntity
import ru.practice.passcontrol.data.model.PassEntity

class PassRepository(private val dao: PassDao) {
    suspend fun create(pass: PassEntity) = dao.insertPass(pass)
    suspend fun find(id: String) = dao.findPass(id)
    fun all(): Flow<List<PassEntity>> = dao.observePasses()
    suspend fun setStatus(id: String, status: String) = dao.updateStatus(id, status)
    suspend fun log(passId: String, result: String) =
        dao.insertCheckLog(CheckLogEntity(passId = passId, checkedAt = System.currentTimeMillis(), result = result))
    fun history(): Flow<List<CheckLogEntity>> = dao.observeHistory()
}
