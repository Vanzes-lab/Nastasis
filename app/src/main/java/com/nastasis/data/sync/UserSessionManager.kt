package com.nastasis.data.sync

import javax.inject.Inject
import javax.inject.Singleton

enum class UserRole {
    MASTER, CLIENT
}

data class UserSession(
    val userRole: UserRole,
    val userUuid: String,
    val masterUuid: String? = null
)

@Singleton
class UserSessionManager @Inject constructor() {
    var currentSession: UserSession? = UserSession(
        userRole = UserRole.MASTER,
        userUuid = "default-master-uuid",
        masterUuid = "default-master-uuid"
    )
}
