package com.nastasis.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@Entity(
    tableName = "requests_to_book",
    indices = [
        Index(value = ["id"], unique = true),
        Index(value = ["masterUuid"]),
        Index(value = ["clientUuid"]),
        Index(value = ["parentRequestUuid"]),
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
            entity = RequestToBookEntity::class,
            parentColumns = ["uuid"],
            childColumns = ["parentRequestUuid"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class RequestToBookEntity(
    @PrimaryKey
    val uuid: String = UUID.randomUUID().toString(),
    val id: String? = null,
    val timeStamp: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val isSynced: Boolean = false,
    val masterUuid: String,
    val clientUuid: String,
    val procedureUuids: List<String> = emptyList(),
    val direction: String,
    val messageText: String,
    val date: LocalDate,
    val time: LocalTime,
    val status: String,
    val parentRequestUuid: String? = null,
    val rejectReason: String? = null
)
