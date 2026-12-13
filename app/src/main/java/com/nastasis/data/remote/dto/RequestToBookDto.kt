package com.nastasis.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RequestToBookDto(
    @SerialName("id") val id: String? = null,
    @SerialName("uuid") val uuid: String,
    @SerialName("updated") val updated: String? = null,
    @SerialName("created") val created: String? = null,
    @SerialName("isDeleted") val isDeleted: Boolean = false,
    @SerialName("masterUuid") val masterUuid: String,
    @SerialName("clientUuid") val clientUuid: String,
    @SerialName("procedureUuids") val procedureUuids: List<String> = emptyList(),
    @SerialName("direction") val direction: String,
    @SerialName("messageText") val messageText: String,
    @SerialName("date") val date: String,
    @SerialName("time") val time: String,
    @SerialName("status") val status: String,
    @SerialName("parentRequestUuid") val parentRequestUuid: String? = null,
    @SerialName("rejectReason") val rejectReason: String? = null
)
