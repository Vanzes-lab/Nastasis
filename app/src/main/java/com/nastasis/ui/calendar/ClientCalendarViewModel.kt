package com.nastasis.ui.calendar

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.dao.MasterDao
import com.nastasis.data.local.dao.MasterScheduleDao
import com.nastasis.data.local.dao.MasterScheduleExceptionDao
import com.nastasis.data.local.dao.ScheduleDao
import com.nastasis.data.local.entity.MasterScheduleEntity
import com.nastasis.data.local.entity.MasterScheduleExceptionEntity
import com.nastasis.data.local.entity.ScheduleEntity
import com.nastasis.data.repository.ScheduleRepository
import com.nastasis.data.sync.SessionState
import com.nastasis.data.sync.UserSessionManager
import com.nastasis.ui.calendar.model.CalendarDayUiModel
import com.nastasis.ui.calendar.model.DayScheduleState
import com.nastasis.ui.calendar.model.DayType
import com.nastasis.ui.calendar.model.TimeSlotUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ClientCalendarViewModel @Inject constructor(
    private val sessionManager: UserSessionManager,
    private val scheduleRepository: ScheduleRepository,
    private val scheduleDao: ScheduleDao,
    private val masterDao: MasterDao,
    private val clientDao: ClientDao,
    private val masterScheduleDao: MasterScheduleDao,
    private val masterScheduleExceptionDao: MasterScheduleExceptionDao
) : ViewModel() {

    private val _currentMonth = MutableStateFlow(YearMonth.now())
    val currentMonth: StateFlow<YearMonth> = _currentMonth.asStateFlow()

    private val _selectedDate = MutableStateFlow<LocalDate?>(null)
    val selectedDate: StateFlow<LocalDate?> = _selectedDate.asStateFlow()

    private val _selectedSlotTime = MutableStateFlow<LocalTime?>(null)
    val selectedSlotTime: StateFlow<LocalTime?> = _selectedSlotTime.asStateFlow()

    private val _cancelState = MutableStateFlow(CancelUiState())
    val cancelState: StateFlow<CancelUiState> = _cancelState.asStateFlow()

    private val sessionFlow = sessionManager.sessionState
        .filterIsInstance<SessionState.Authenticated>()
        .map { it.session }

    val calendarDays: StateFlow<List<CalendarDayUiModel>> = sessionFlow.flatMapLatest { session ->
        val masterUuid = session.masterUuid ?: ""
        val clientUuid = session.userUuid

        if (masterUuid.isBlank()) {
            flowOf(emptyList())
        } else {
            combine(
                _currentMonth,
                scheduleRepository.getSchedulesForClient(clientUuid),
                masterScheduleDao.getActiveByMasterUuid(masterUuid),
                masterScheduleExceptionDao.getActiveByMasterUuid(masterUuid)
            ) { month, clientSchedules, masterSchedules, exceptions ->
                buildCalendarDaysForMonth(
                    yearMonth = month,
                    clientSchedules = clientSchedules,
                    masterSchedules = masterSchedules,
                    exceptions = exceptions
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val dayScheduleState: StateFlow<DayScheduleState?> = combine(
        selectedDate,
        sessionFlow
    ) { date, session ->
        Pair(date, session)
    }.flatMapLatest { (date, session) ->
        val masterUuid = session?.masterUuid ?: ""
        val clientUuid = session?.userUuid ?: ""
        if (date == null || masterUuid.isBlank()) {
            flowOf(null)
        } else {
            combine(
                scheduleRepository.getSchedulesForMasterAndDate(masterUuid, date),
                masterScheduleDao.getActiveByMasterUuid(masterUuid),
                masterScheduleExceptionDao.getActiveByMasterUuid(masterUuid)
            ) { allMasterSchedules, masterSchedules, exceptions ->
                buildDayScheduleState(
                    date = date,
                    clientUuid = clientUuid,
                    allMasterSchedules = allMasterSchedules,
                    masterSchedules = masterSchedules,
                    exceptions = exceptions
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun nextMonth() { _currentMonth.value = _currentMonth.value.plusMonths(1) }
    fun previousMonth() { _currentMonth.value = _currentMonth.value.minusMonths(1) }

    fun selectDate(date: LocalDate?) {
        _selectedDate.value = date
        _selectedSlotTime.value = null
    }

    fun selectSlotTime(time: LocalTime) {
        _selectedSlotTime.value = if (_selectedSlotTime.value == time) null else time
    }

    fun dismissBottomSheet() {
        _selectedDate.value = null
        _selectedSlotTime.value = null
    }

    fun resetCancelState() {
        _cancelState.value = CancelUiState()
    }

    fun cancelBookingByClient(scheduleUuid: String, reason: String) {
        if (reason.trim().length < 20 || _cancelState.value.isCancelling) return
        viewModelScope.launch {
            _cancelState.update { it.copy(isCancelling = true) }
            val schedule = scheduleDao.getByUuid(scheduleUuid)
            if (schedule == null) {
                _cancelState.update { it.copy(isCancelling = false) }
                return@launch
            }

            scheduleRepository.cancelScheduleWithServer(
                scheduleUuid = scheduleUuid,
                reason = reason,
                isCancelledByMaster = false
            ).onSuccess {
                val client = sessionManager.getCurrentSession()?.let { clientDao.getByUuid(it.userUuid) }
                val master = masterDao.getByUuid(schedule.masterUuid)
                val clientName = if (client != null) "${client.firstName} ${client.lastName}".trim() else "Клиент"

                val dateFormatted = schedule.date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("ru")))
                val timeFormatted = schedule.time.format(DateTimeFormatter.ofPattern("HH:mm"))

                val message = "Клиент $clientName отменил запись на $dateFormatted в $timeFormatted. Причина: ${reason.trim()}"

                val phone = master?.phone ?: ""
                val cleanPhone = phone.replace(Regex("[^0-9]"), "")
                val whatsappUrl = "https://wa.me/$cleanPhone?text=${Uri.encode(message)}"
                val whatsappIntent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))

                _cancelState.value = CancelUiState(
                    isCancelling = false,
                    isSuccess = true,
                    isError = false,
                    message = "Запись успешно отменена",
                    whatsAppIntent = whatsappIntent
                )
            }.onFailure {
                _cancelState.value = CancelUiState(
                    isCancelling = false,
                    isSuccess = false,
                    isError = true,
                    message = "Не удалось отменить запись, проверьте доступ к интернету и повторите попытку, либо оповестите мастера/клиента по телефону или whatsapp",
                    whatsAppIntent = null
                )
            }
        }
    }

    private fun buildCalendarDaysForMonth(
        yearMonth: YearMonth,
        clientSchedules: List<ScheduleEntity>,
        masterSchedules: List<MasterScheduleEntity>,
        exceptions: List<MasterScheduleExceptionEntity>
    ): List<CalendarDayUiModel> {
        val daysList = mutableListOf<CalendarDayUiModel>()

        val firstDayOfWeek = yearMonth.atDay(1).dayOfWeek.value
        val leadingEmptyCells = firstDayOfWeek - 1

        for (i in 0 until leadingEmptyCells) {
            daysList.add(CalendarDayUiModel(null, null, DayType.WORKING_DAY, false))
        }

        val today = LocalDate.now()
        val daysInMonth = yearMonth.lengthOfMonth()

        val masterSchedulesByDayOfWeek = masterSchedules.associateBy { it.dayOfWeek }
        val exceptionsByDate = exceptions.associateBy { it.exceptionDate }
        val clientActiveSchedulesByDate = clientSchedules
            .filter { it.status == "Active" && !it.isDeleted }
            .groupBy { it.date }

        for (day in 1..daysInMonth) {
            val date = yearMonth.atDay(day)
            val isToday = (date == today)

            val exception = exceptionsByDate[date]
            val weeklySchedule = masterSchedulesByDayOfWeek[date.dayOfWeek.value]
            val hasClientBooking = clientActiveSchedulesByDate[date]?.isNotEmpty() == true

            val isDayOff = when {
                exception != null -> exception.isDayOff
                weeklySchedule != null -> weeklySchedule.isDayOff
                else -> false
            }

            val dayType = when {
                isDayOff -> DayType.DAY_OFF
                hasClientBooking -> DayType.HAS_BOOKINGS
                else -> DayType.WORKING_DAY
            }

            daysList.add(CalendarDayUiModel(date, day, dayType, isToday))
        }

        return daysList
    }

    private fun buildDayScheduleState(
        date: LocalDate,
        clientUuid: String,
        allMasterSchedules: List<ScheduleEntity>,
        masterSchedules: List<MasterScheduleEntity>,
        exceptions: List<MasterScheduleExceptionEntity>
    ): DayScheduleState {
        val exception = exceptions.find { it.exceptionDate == date }
        val weeklySchedule = masterSchedules.find { it.dayOfWeek == date.dayOfWeek.value }

        val isScheduleConfigured = (exception != null || weeklySchedule != null)

        val (isDayOff, startTime, endTime) = when {
            exception != null -> Triple(exception.isDayOff, exception.startTime, exception.endTime)
            weeklySchedule != null -> Triple(weeklySchedule.isDayOff, weeklySchedule.startTime, weeklySchedule.endTime)
            else -> Triple(true, null, null)
        }

        if (!isScheduleConfigured) {
            return DayScheduleState(date = date, isDayOff = false, isScheduleConfigured = false, slots = emptyList())
        }

        if (isDayOff || startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            return DayScheduleState(date = date, isDayOff = true, isScheduleConfigured = true, slots = emptyList())
        }

        val slotStartTime: LocalTime = startTime
        val slotEndTime: LocalTime = endTime

        val allBookings = allMasterSchedules.filter { !it.isDeleted }
        val slots = mutableListOf<TimeSlotUiModel>()

        var currentSlotStart = slotStartTime
        while (currentSlotStart.isBefore(slotEndTime)) {
            val currentSlotEnd = currentSlotStart.plusMinutes(30)

            val booking = allBookings.find { schedule ->
                val bookingStart = schedule.time
                val bookingEnd = bookingStart.plusMinutes(schedule.duration.toLong())
                currentSlotStart.isBefore(bookingEnd) && currentSlotEnd.isAfter(bookingStart)
            }

            if (booking != null) {
                val isMyBooking = (booking.clientUuid == clientUuid)
                val label = when {
                    booking.status == "Cancelled" -> "Отменено"
                    isMyBooking -> "Моя запись"
                    else -> "Занято"
                }

                slots.add(
                    TimeSlotUiModel(
                        time = currentSlotStart,
                        isAvailable = false,
                        schedule = booking,
                        clientName = label,
                        procedureName = null
                    )
                )
            } else {
                slots.add(TimeSlotUiModel(time = currentSlotStart, isAvailable = true))
            }

            currentSlotStart = currentSlotEnd
        }

        return DayScheduleState(date = date, isDayOff = false, isScheduleConfigured = true, slots = slots)
    }
}
