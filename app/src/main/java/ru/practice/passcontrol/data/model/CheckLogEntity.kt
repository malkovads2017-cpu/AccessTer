package ru.practice.passcontrol.data.model

import androidx.room.*

@Entity(
    tableName = "check_logs",
    foreignKeys = [ForeignKey(
        entity = PassEntity::class,
        parentColumns = ["id"],
        childColumns = ["passId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("passId"), Index("checkedAt")]
)
data class CheckLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val passId: String,
    val checkedAt: Long,
    val result: String
)
