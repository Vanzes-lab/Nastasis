package com.nastasis.ui.calendar.model

import java.time.LocalDate

enum class DayType {
    WORKING_DAY,
    DAY_OFF,
    HAS_BOOKINGS
}

data class CalendarDayUiModel(
    val date: LocalDate?, // null для пустых ячеек выравнивания
    val dayOfMonth: Int?,
    val dayType: DayType,
    val isToday: Boolean
)
