package ru.practice.passcontrol.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.practice.passcontrol.data.model.PassEntity
import ru.practice.passcontrol.data.model.CheckLogEntity

@Dao
interface PassDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPass(pass: PassEntity)

    @Query("SELECT * FROM passes WHERE id = :id LIMIT 1")
    suspend fun findPass(id: String): PassEntity?

    @Query("SELECT * FROM passes ORDER BY createdAt DESC")
    fun observePasses(): Flow<List<PassEntity>>

    @Query("UPDATE passes SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Insert
    suspend fun insertCheckLog(log: CheckLogEntity)

    @Query("SELECT * FROM check_logs ORDER BY checkedAt DESC")
    fun observeHistory(): Flow<List<CheckLogEntity>>
}
