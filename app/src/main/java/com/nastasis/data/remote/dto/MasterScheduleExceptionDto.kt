package com.nastasis.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MasterScheduleExceptionDto(
    @SerialName("id") val id: String? = null,
    @SerialName("uuid") val uuid: String,
    @SerialName("updated") val updated: String? = null,
    @SerialName("created") val created: String? = null,
    @SerialName("isDeleted") val isDeleted: Boolean = false,
    @SerialName("masterUuid") val masterUuid: String,
    @SerialName("exceptionDate") val exceptionDate: String,
    @SerialName("isDayOff") val isDayOff: Boolean,
    @SerialName("startTime") val startTime: String? = null,
    @SerialName("endTime") val endTime: String? = null,
    @SerialName("reason") val reason: String? = null
)
