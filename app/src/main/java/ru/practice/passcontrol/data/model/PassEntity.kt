package ru.practice.passcontrol.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "passes")
data class PassEntity(
    @PrimaryKey val id: String,
    val visitorName: String,
    val organization: String?,
    val invitedBy: String,
    val purpose: String,
    val validFrom: Long,
    val validUntil: Long,
    val status: String,
    val createdAt: Long
)
