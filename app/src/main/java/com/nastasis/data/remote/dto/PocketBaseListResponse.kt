package com.nastasis.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PocketBaseListResponse<T>(
    @SerialName("page") val page: Int,
    @SerialName("perPage") val perPage: Int,
    @SerialName("totalItems") val totalItems: Int,
    @SerialName("totalPages") val totalPages: Int,
    @SerialName("items") val items: List<T>
)
