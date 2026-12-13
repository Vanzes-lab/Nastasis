package com.nastasis.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MasterScheduleDto(
    @SerialName("id") val id: String? = null,
    @SerialName("uuid") val uuid: String,
    @SerialName("updated") val updated: String? = null,
    @SerialName("created") val created: String? = null,
    @SerialName("isDeleted") val isDeleted: Boolean = false,
    @SerialName("masterUuid") val masterUuid: String,
    @SerialName("dayOfWeek") val dayOfWeek: Int,
    @SerialName("startTime") val startTime: String,
    @SerialName("endTime") val endTime: String,
    @SerialName("isDayOff") val isDayOff: Boolean
)
