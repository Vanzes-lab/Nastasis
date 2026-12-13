package com.nastasis.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "masters",
    indices = [
        Index(value = ["id"], unique = true),
        Index(value = ["email"], unique = true),
        Index(value = ["timeStamp"])
    ]
)
data class MasterEntity(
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
    val description: String,
    val password: String? = null,
    val status: String = "Active"
)
