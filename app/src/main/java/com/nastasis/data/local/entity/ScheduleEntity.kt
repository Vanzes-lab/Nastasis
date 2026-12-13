package com.nastasis.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@Entity(
    tableName = "schedules",
    indices = [
        Index(value = ["id"], unique = true),
        Index(value = ["masterUuid"]),
        Index(value = ["clientUuid"]),
        Index(value = ["procedureUuid"]),
        Index(value = ["date"]),
        Index(value = ["timeStamp"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = MasterEntity::class,
            parentColumns = ["uuid"],
            childColumns = ["masterUuid"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["uuid"],
            childColumns = ["clientUuid"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProcedureEntity::class,
            parentColumns = ["uuid"],
            childColumns = ["procedureUuid"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ScheduleEntity(
    @PrimaryKey
    val uuid: String = UUID.randomUUID().toString(),
    val id: String? = null,
    val timeStamp: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val isSynced: Boolean = false,
    val masterUuid: String,
    val clientUuid: String,
    val procedureUuid: String,
    val date: LocalDate,
    val time: LocalTime,
    val duration: Int, // duration in minutes
    val status: String, // Active, Cancelled, Completed
    val clientCancelReason: String? = null,
    val masterCancelReason: String? = null
)
