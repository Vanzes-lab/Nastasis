package com.nastasis.ui.calendar

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.dao.MasterDao
import com.nastasis.data.local.dao.MasterScheduleDao
import com.nastasis.data.local.dao.MasterScheduleExceptionDao
import com.nastasis.data.local.dao.ProcedureDao
import com.nastasis.data.local.dao.ScheduleDao
import com.nastasis.data.local.entity.ClientEntity
import com.nastasis.data.local.entity.MasterScheduleEntity
import com.nastasis.data.local.entity.MasterScheduleExceptionEntity
import com.nastasis.data.local.entity.ProcedureEntity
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

data class CancelUiState(
    val isCancelling: Boolean = false,
    val isSuccess: Boolean = false,
    val isError: Boolean = false,
    val message: String = "",
    val whatsAppIntent: Intent? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MasterCalendarViewModel @Inject constructor(
    private val sessionManager: UserSessionManager,
    private val scheduleRepository: ScheduleRepository,
    private val scheduleDao: ScheduleDao,
    private val masterDao: MasterDao,
    private val masterScheduleDao: MasterScheduleDao,
    private val masterScheduleExceptionDao: MasterScheduleExceptionDao,
    private val clientDao: ClientDao,
    private val procedureDao: ProcedureDao
) : ViewModel() {

    private val _currentMonth = MutableStateFlow(YearMonth.now())
    val currentMonth: StateFlow<YearMonth> = _currentMonth.asStateFlow()

    private val _selectedDate = MutableStateFlow<LocalDate?>(null)
    val selectedDate: StateFlow<LocalDate?> = _selectedDate.asStateFlow()

    private val _selectedSlotTime = MutableStateFlow<LocalTime?>(null)
    val selectedSlotTime: StateFlow<LocalTime?> = _selectedSlotTime.asStateFlow()

    private val _cancelState = MutableStateFlow(CancelUiState())
    val cancelState: StateFlow<CancelUiState> = _cancelState.asStateFlow()

    private val masterUuidFlow: Flow<String> = sessionManager.sessionState
        .filterIsInstance<SessionState.Authenticated>()
        .map { it.session.masterUuid ?: it.session.userUuid }

    val calendarDays: StateFlow<List<CalendarDayUiModel>> = masterUuidFlow.flatMapLatest { masterUuid ->
        if (masterUuid.isBlank()) {
            flowOf(emptyList())
        } else {
            combine(
                _currentMonth,
                scheduleRepository.getSchedulesForMaster(masterUuid),
                masterScheduleDao.getActiveByMasterUuid(masterUuid),
                masterScheduleExceptionDao.getActiveByMasterUuid(masterUuid)
            ) { month, schedules, masterSchedules, exceptions ->
                buildCalendarDaysForMonth(
                    yearMonth = month,
                    schedules = schedules,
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
        masterUuidFlow
    ) { date, masterUuid ->
        Pair(date, masterUuid)
    }.flatMapLatest { (date, masterUuid) ->
        if (date == null || masterUuid.isBlank()) {
            flowOf(null)
        } else {
            combine(
                scheduleRepository.getSchedulesForMasterAndDate(masterUuid, date),
                masterScheduleDao.getActiveByMasterUuid(masterUuid),
                masterScheduleExceptionDao.getActiveByMasterUuid(masterUuid),
                clientDao.getActiveByMasterUuid(masterUuid),
                procedureDao.getActiveByMasterUuid(masterUuid)
            ) { schedules, masterSchedules, exceptions, clients, procedures ->
                buildDayScheduleState(
                    date = date,
                    schedules = schedules,
                    masterSchedules = masterSchedules,
                    exceptions = exceptions,
                    clients = clients,
                    procedures = procedures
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

    fun cancelBookingByMaster(scheduleUuid: String, reason: String) {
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
                isCancelledByMaster = true
            ).onSuccess {
                val client = clientDao.getByUuid(schedule.clientUuid)
                val masterUuid = sessionManager.getCurrentSession()?.let { it.masterUuid ?: it.userUuid } ?: schedule.masterUuid
                val master = masterDao.getByUuid(masterUuid)
                val masterName = if (master != null) "${master.firstName} ${master.lastName}".trim() else "Мастер"
                val clientName = if (client != null) "${client.firstName} ${client.lastName}".trim() else "Клиент"

                val dateFormatted = schedule.date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("ru")))
                val timeFormatted = schedule.time.format(DateTimeFormatter.ofPattern("HH:mm"))

                val message = "Уважаемый(ая) $clientName! Ваша запись к мастеру $masterName на $dateFormatted в $timeFormatted отменена мастером. Причина: ${reason.trim()}"

                val phone = client?.phone ?: ""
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
        schedules: List<ScheduleEntity>,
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
        val activeSchedulesByDate = schedules
            .filter { (it.status == "Active" || it.status == "Draft") && !it.isDeleted }
            .groupBy { it.date }

        for (day in 1..daysInMonth) {
            val date = yearMonth.atDay(day)
            val isToday = (date == today)

            val exception = exceptionsByDate[date]
            val weeklySchedule = masterSchedulesByDayOfWeek[date.dayOfWeek.value]
            val hasBookings = activeSchedulesByDate[date]?.isNotEmpty() == true

            val isDayOff = when {
                exception != null -> exception.isDayOff
                weeklySchedule != null -> weeklySchedule.isDayOff
                else -> false
            }

            val dayType = when {
                isDayOff -> DayType.DAY_OFF
                hasBookings -> DayType.HAS_BOOKINGS
                else -> DayType.WORKING_DAY
            }

            daysList.add(CalendarDayUiModel(date, day, dayType, isToday))
        }

        return daysList
    }

    private fun buildDayScheduleState(
        date: LocalDate,
        schedules: List<ScheduleEntity>,
        masterSchedules: List<MasterScheduleEntity>,
        exceptions: List<MasterScheduleExceptionEntity>,
        clients: List<ClientEntity>,
        procedures: List<ProcedureEntity>
    ): DayScheduleState {
        val clientsMap = clients.associateBy { it.uuid }
        val proceduresMap = procedures.associateBy { it.uuid }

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

        val allBookings = schedules.filter { !it.isDeleted }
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
                val client = clientsMap[booking.clientUuid]
                val clientName = if (client != null) "${client.firstName} ${client.lastName}" else "Клиент"

                val procedureNames = booking.procedureUuids.mapNotNull { proceduresMap[it]?.name }.joinToString(", ")
                val procedureName = if (procedureNames.isNotBlank()) procedureNames else "Процедура"

                slots.add(
                    TimeSlotUiModel(
                        time = currentSlotStart,
                        isAvailable = false,
                        schedule = booking,
                        clientName = when (booking.status) {
                            "Draft" -> "[Черновик] $clientName"
                            "Cancelled" -> "[Отменено] $clientName"
                            else -> clientName
                        },
                        procedureName = procedureName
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
