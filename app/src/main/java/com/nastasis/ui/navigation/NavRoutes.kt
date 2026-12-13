package com.nastasis.ui.navigation

import android.net.Uri

object NavRoutes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val ROLE_SELECTION = "role_selection/{email}"
    const val CLIENT_NOT_LINKED = "client_not_linked"
    const val MASTER_CALENDAR = "master_calendar"
    const val CLIENT_CALENDAR = "client_calendar"

    fun roleSelection(email: String): String {
        val encodedEmail = Uri.encode(email)
        return "role_selection/$encodedEmail"
    }
}
