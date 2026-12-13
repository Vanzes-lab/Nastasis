package com.nastasis.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@Entity(
    tableName = "master_schedule_exceptions",
    indices = [
        Index(value = ["id"], unique = true),
        Index(value = ["masterUuid"]),
        Index(value = ["exceptionDate"]),
        Index(value = ["timeStamp"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = MasterEntity::class,
            parentColumns = ["uuid"],
            childColumns = ["masterUuid"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class MasterScheduleExceptionEntity(
    @PrimaryKey
    val uuid: String = UUID.randomUUID().toString(),
    val id: String? = null,
    val timeStamp: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val isSynced: Boolean = false,
    val masterUuid: String,
    val exceptionDate: LocalDate,
    val isDayOff: Boolean,
    val startTime: LocalTime?,
    val endTime: LocalTime?,
    val reason: String?
)
