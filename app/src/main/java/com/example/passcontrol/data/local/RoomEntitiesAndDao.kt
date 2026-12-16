package com.example.passcontrol.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction

@Entity(
    tableName = "passes",
    indices = [
        Index(value = ["visit_date"], name = "idx_passes_visit_date"),
        Index(value = ["status"], name = "idx_passes_status")
    ]
)
data class PassEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "visitor_name")
    val visitorName: String,
    @ColumnInfo(name = "doc_last4")
    val docLast4: String,
    val purpose: String,
    @ColumnInfo(name = "host_employee")
    val hostEmployee: String,
    @ColumnInfo(name = "visit_date")
    val visitDate: String,
    @ColumnInfo(name = "time_from")
    val timeFrom: String,
    @ColumnInfo(name = "time_to")
    val timeTo: String,
    val status: String,
    @ColumnInfo(name = "qr_payload")
    val qrPayload: String,
    @ColumnInfo(name = "created_at")
    val createdAt: String
)

@Entity(
    tableName = "check_logs",
    foreignKeys = [
        ForeignKey(
            entity = PassEntity::class,
            parentColumns = ["id"],
            childColumns = ["pass_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["pass_id"], name = "idx_check_logs_pass_id"),
        Index(value = ["checked_at"], name = "idx_check_logs_checked_at")
    ]
)
data class CheckLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "pass_id")
    val passId: String?,
    @ColumnInfo(name = "checked_at")
    val checkedAt: String,
    @ColumnInfo(name = "guard_name")
    val guardName: String,
    @ColumnInfo(name = "result_status")
    val resultStatus: String,
    @ColumnInfo(name = "reject_reason")
    val rejectReason: String?
)

@Dao
interface PassDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insertPass(pass: PassEntity)

    @Query("SELECT * FROM passes WHERE id = :passId LIMIT 1")
    fun getPassById(passId: String): PassEntity?

    @Query("SELECT * FROM passes ORDER BY created_at DESC")
    fun getAllPasses(): List<PassEntity>

    @Query("SELECT * FROM passes WHERE status = :status ORDER BY visit_date ASC, time_from ASC")
    fun getPassesByStatus(status: String): List<PassEntity>

    @Query("UPDATE passes SET status = :newStatus WHERE id = :passId AND status = 'ACTIVE'")
    fun transitionActiveStatus(passId: String, newStatus: String): Int

    @Insert
    fun insertCheckLog(log: CheckLogEntity): Long

    @Query("SELECT * FROM check_logs ORDER BY checked_at DESC, id DESC")
    fun getAllCheckLogs(): List<CheckLogEntity>

    @Transaction
    fun confirmEntryAtomic(passId: String, checkedAt: String, guardName: String): Boolean {
        val updated = transitionActiveStatus(passId, "USED")
        if (updated == 1) {
            insertCheckLog(
                CheckLogEntity(
                    passId = passId,
                    checkedAt = checkedAt,
                    guardName = guardName,
                    resultStatus = "ALLOWED",
                    rejectReason = null
                )
            )
            return true
        }
        return false
    }
}

@Database(
    entities = [PassEntity::class, CheckLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun passDao(): PassDao
}
