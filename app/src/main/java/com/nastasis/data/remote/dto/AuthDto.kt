package com.nastasis.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PasswordAuthRequest(
    @SerialName("identity") val identity: String,
    @SerialName("password") val password: String
)

@Serializable
data class CreateUserRequest(
    @SerialName("email") val email: String,
    @SerialName("password") val password: String,
    @SerialName("passwordConfirm") val passwordConfirm: String,
    @SerialName("name") val name: String = "",
    @SerialName("emailVisibility") val emailVisibility: Boolean = true
)

@Serializable
data class UserRecord(
    @SerialName("id") val id: String,
    @SerialName("email") val email: String? = null,
    @SerialName("name") val name: String = ""
)

@Serializable
data class AuthResponse(
    @SerialName("token") val token: String,
    @SerialName("record") val record: UserRecord
)
