package com.nastasis.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ClientDto(
    @SerialName("id") val id: String? = null,
    @SerialName("uuid") val uuid: String,
    @SerialName("updated") val updated: String? = null,
    @SerialName("created") val created: String? = null,
    @SerialName("isDeleted") val isDeleted: Boolean = false,
    @SerialName("email") val email: String,
    @SerialName("firstName") val firstName: String,
    @SerialName("lastName") val lastName: String,
    @SerialName("phone") val phone: String,
    @SerialName("password") val password: String? = null,
    @SerialName("masterUuid") val masterUuid: String
)
