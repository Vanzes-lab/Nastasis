package com.nastasis.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ScheduleDto(
    @SerialName("id") val id: String? = null,
    @SerialName("uuid") val uuid: String,
    @SerialName("updated") val updated: String? = null,
    @SerialName("created") val created: String? = null,
    @SerialName("isDeleted") val isDeleted: Boolean = false,
    @SerialName("masterUuid") val masterUuid: String,
    @SerialName("clientUuid") val clientUuid: String,
    @SerialName("procedureUuids") val procedureUuids: List<String> = emptyList(),
    @SerialName("date") val date: String,
    @SerialName("time") val time: String,
    @SerialName("duration") val duration: Int,
    @SerialName("status") val status: String,
    @SerialName("clientCancelReason") val clientCancelReason: String? = null,
    @SerialName("masterCancelReason") val masterCancelReason: String? = null
)
