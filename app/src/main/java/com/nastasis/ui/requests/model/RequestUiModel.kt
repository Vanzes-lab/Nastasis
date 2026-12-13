package com.nastasis.ui.requests.model

import com.nastasis.data.local.entity.RequestToBookEntity

data class RequestUiModel(
    val request: RequestToBookEntity,
    val clientName: String
)

enum class ChatAction {
    REPLY,
    ACCEPT,
    REJECT
}
