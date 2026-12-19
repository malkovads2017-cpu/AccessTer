package ru.college.propusk.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users", indices = [Index(value = ["login"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val login: String,
    @ColumnInfo(name = "full_name") val fullName: String,
    val role: String,
    @ColumnInfo(name = "pin_hash") val pinHash: String,
    val salt: String,
    @ColumnInfo(name = "failed_attempts") val failedAttempts: Int = 0,
    @ColumnInfo(name = "locked_until") val lockedUntil: Long = 0
)

@Entity(
    tableName = "passes",
    indices = [
        Index(value = ["token"], unique = true),
        Index(value = ["owner_id"]),
        Index(value = ["valid_from"])
    ]
)
data class PassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    @ColumnInfo(name = "last_name") val lastName: String,
    @ColumnInfo(name = "first_name") val firstName: String,
    @ColumnInfo(name = "middle_name") val middleName: String,
    @ColumnInfo(name = "document_type") val documentType: String,
    @ColumnInfo(name = "document_number") val documentNumber: String,
    val organization: String,
    val purpose: String,
    @ColumnInfo(name = "vehicle_number") val vehicleNumber: String,
    @ColumnInfo(name = "valid_from") val validFrom: Long,
    @ColumnInfo(name = "valid_to") val validTo: Long,
    val status: String,
    val token: String,
    @ColumnInfo(name = "owner_id") val ownerId: Long,
    @ColumnInfo(name = "owner_name") val ownerName: String,
    @ColumnInfo(name = "search_text") val searchText: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(tableName = "pass_events", indices = [Index(value = ["pass_id"]), Index(value = ["timestamp"])])
data class PassEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "pass_id") val passId: Long?,
    @ColumnInfo(name = "pass_number") val passNumber: String,
    val type: String,
    @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "user_name") val userName: String,
    val timestamp: Long,
    val comment: String
)
