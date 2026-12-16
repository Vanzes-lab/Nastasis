package com.nastasis.ui.navigation

import java.time.LocalDate
import java.time.LocalTime

object NavRoutes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val REGISTER_MASTER = "register_master"
    const val CLIENT_NOT_LINKED = "client_not_linked"
    const val MASTER_CALENDAR = "master_calendar"
    const val CLIENT_CALENDAR = "client_calendar"
    const val CREATE_BOOKING = "create_booking/{date}/{time}"
    const val CREATE_CLIENT = "create_client"
    const val MASTER_REQUESTS = "master_requests"
    const val CLIENT_REQUEST_BOOKING = "client_request_booking/{date}/{time}"
    const val CLIENT_REQUESTS = "client_requests"
    const val CHAT = "chat/{requestUuid}"
    const val PROCEDURES_LIST = "procedures_list"
    const val CLIENTS_LIST = "clients_list"
    const val MASTER_SCHEDULE_SETTINGS = "master_schedule_settings"
    const val MASTER_EXCEPTIONS = "master_exceptions"
    const val SETTINGS = "settings"

    fun createBooking(date: LocalDate, time: LocalTime): String {
        return "create_booking/$date/$time"
    }

    fun clientRequestBooking(date: LocalDate, time: LocalTime): String {
        return "client_request_booking/$date/$time"
    }

    fun chat(requestUuid: String): String {
        return "chat/$requestUuid"
    }
}
