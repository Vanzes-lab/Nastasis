package com.nastasis.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "clients",
    indices = [
        Index(value = ["id"], unique = true),
        Index(value = ["masterUuid"]),
        Index(value = ["email"]),
        Index(value = ["timeStamp"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = MasterEntity::class,
            parentColumns = ["uuid"],
            childColumns = ["masterUuid"],
            onDelete = ForeignKey.NO_ACTION
        )
    ]
)
data class ClientEntity(
    @PrimaryKey
    val uuid: String = UUID.randomUUID().toString(),
    val id: String? = null,
    val timeStamp: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val isSynced: Boolean = false,
    val email: String,
    val firstName: String,
    val lastName: String,
    val phone: String,
    val password: String? = null,
    val masterUuid: String
)
