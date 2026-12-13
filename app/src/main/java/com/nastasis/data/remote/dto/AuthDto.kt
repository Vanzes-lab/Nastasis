package com.nastasis.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AuthResponseDto(
    @SerialName("token") val token: String,
    @SerialName("record") val record: UserRecordDto
)

@Serializable
data class UserRecordDto(
    @SerialName("id") val id: String,
    @SerialName("email") val email: String,
    @SerialName("username") val username: String? = null
)

@Serializable
data class AuthRequestDto(
    @SerialName("identity") val identity: String,
    @SerialName("password") val password: String
)
