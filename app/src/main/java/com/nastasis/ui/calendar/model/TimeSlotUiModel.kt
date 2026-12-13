package com.nastasis.ui.calendar.model

import com.nastasis.data.local.entity.ScheduleEntity
import java.time.LocalDate
import java.time.LocalTime

data class TimeSlotUiModel(
    val time: LocalTime,
    val isAvailable: Boolean,
    val schedule: ScheduleEntity? = null,
    val clientName: String? = null,
    val procedureName: String? = null
)

data class DayScheduleState(
    val date: LocalDate,
    val isDayOff: Boolean,
    val isScheduleConfigured: Boolean,
    val slots: List<TimeSlotUiModel>
)
