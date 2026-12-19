package ru.college.propusk.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int

    @Query("SELECT * FROM users WHERE login = :login LIMIT 1")
    suspend fun findByLogin(login: String): UserEntity?

    @Insert
    suspend fun insertAll(users: List<UserEntity>)

    @Query("UPDATE users SET failed_attempts = :attempts, locked_until = :lockedUntil WHERE id = :id")
    suspend fun updateLock(id: Long, attempts: Int, lockedUntil: Long)
}

@Dao
interface PassDao {
    // Поиск идёт по полю search_text в нижнем регистре:
    // LIKE в SQLite не умеет сравнивать кириллицу без учёта регистра.
    @Query(
        """
        SELECT * FROM passes
        WHERE (:ownerId IS NULL OR owner_id = :ownerId)
          AND (:query = '' OR search_text LIKE '%' || :query || '%')
        ORDER BY valid_from DESC, id DESC
        """
    )
    fun observe(ownerId: Long?, query: String): Flow<List<PassEntity>>

    @Query("SELECT * FROM passes WHERE id = :id")
    fun observeById(id: Long): Flow<PassEntity?>

    @Query("SELECT * FROM passes WHERE id = :id")
    suspend fun findById(id: Long): PassEntity?

    @Insert
    suspend fun insert(pass: PassEntity): Long

    @Update
    suspend fun update(pass: PassEntity)

    @Query("UPDATE passes SET status = :status, updated_at = :updatedAt WHERE id = :id")
    suspend fun setStatus(id: Long, status: String, updatedAt: Long)

    @Query("DELETE FROM passes WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PassEventDao {
    @Insert
    suspend fun insert(event: PassEventEntity): Long

    @Query("SELECT * FROM pass_events WHERE pass_id = :passId ORDER BY timestamp DESC, id DESC")
    fun observeForPass(passId: Long): Flow<List<PassEventEntity>>

    @Query("SELECT * FROM pass_events ORDER BY timestamp DESC, id DESC LIMIT :limit")
    fun observeLatest(limit: Int): Flow<List<PassEventEntity>>
}
