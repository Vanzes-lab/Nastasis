package com.nastasis.ui.booking

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.dao.MasterDao
import com.nastasis.data.local.dao.ProcedureDao
import com.nastasis.data.local.entity.ClientEntity
import com.nastasis.data.local.entity.ProcedureEntity
import com.nastasis.data.local.entity.ScheduleEntity
import com.nastasis.data.repository.ScheduleRepository
import com.nastasis.data.sync.SessionState
import com.nastasis.data.sync.UserSessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class CreateBookingUiState(
    val selectedClient: ClientEntity? = null,
    val selectedProcedure: ProcedureEntity? = null,
    val durationMinutes: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false,
    val whatsAppIntent: Intent? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CreateBookingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sessionManager: UserSessionManager,
    private val masterDao: MasterDao,
    private val clientDao: ClientDao,
    private val procedureDao: ProcedureDao,
    private val scheduleRepository: ScheduleRepository
) : ViewModel() {

    val date: LocalDate = LocalDate.parse(savedStateHandle.get<String>("date") ?: LocalDate.now().toString())
    val time: LocalTime = LocalTime.parse(savedStateHandle.get<String>("time") ?: "09:00")

    private val _uiState = MutableStateFlow(CreateBookingUiState())
    val uiState: StateFlow<CreateBookingUiState> = _uiState.asStateFlow()

    private val masterUuidFlow: Flow<String> = sessionManager.sessionState
        .filterIsInstance<SessionState.Authenticated>()
        .map { it.session.masterUuid ?: it.session.userUuid }

    val clients: StateFlow<List<ClientEntity>> = masterUuidFlow.flatMapLatest { masterUuid ->
        if (masterUuid.isBlank()) flowOf(emptyList()) else clientDao.getActiveByMasterUuid(masterUuid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val procedures: StateFlow<List<ProcedureEntity>> = masterUuidFlow.flatMapLatest { masterUuid ->
        if (masterUuid.isBlank()) flowOf(emptyList()) else procedureDao.getActiveByMasterUuid(masterUuid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onClientSelected(client: ClientEntity) {
        _uiState.update { it.copy(selectedClient = client, error = null) }
    }

    fun onProcedureSelected(procedure: ProcedureEntity) {
        _uiState.update {
            it.copy(
                selectedProcedure = procedure,
                durationMinutes = procedure.duration.toString(),
                error = null
            )
        }
    }

    fun onDurationChanged(duration: String) {
        _uiState.update { it.copy(durationMinutes = duration, error = null) }
    }

    fun resetForm() {
        _uiState.value = CreateBookingUiState()
    }

    fun isFormValid(): Boolean {
        val state = _uiState.value
        val duration = state.durationMinutes.toIntOrNull()
        return state.selectedClient != null &&
                state.selectedProcedure != null &&
                duration != null &&
                duration > 0 &&
                duration % 15 == 0
    }

    fun saveBooking() {
        val state = _uiState.value
        val client = state.selectedClient ?: return
        val procedure = state.selectedProcedure ?: return
        val duration = state.durationMinutes.toIntOrNull() ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }

            val masterUuid = sessionManager.getCurrentSession()?.let { it.masterUuid ?: it.userUuid } ?: ""

            // 1. Валидация пересечений по времени
            val hasConflict = scheduleRepository.checkTimeConflict(
                masterUuid = masterUuid,
                date = date,
                startTime = time,
                durationMinutes = duration
            )

            if (hasConflict) {
                _uiState.update { it.copy(isSaving = false, error = "Это время уже занято") }
                return@launch
            }

            // 2. Создание ScheduleEntity
            val schedule = ScheduleEntity(
                masterUuid = masterUuid,
                clientUuid = client.uuid,
                procedureUuid = procedure.uuid,
                date = date,
                time = time,
                duration = duration,
                status = "Active",
                isSynced = false
            )
            scheduleRepository.saveSchedule(schedule)

            // 3. Получение имени мастера и создание WhatsApp сообщения строго по ТЗ
            val master = masterDao.getByUuid(masterUuid)
            val masterName = if (master != null) "${master.firstName} ${master.lastName}".trim() else "мастеру"

            val dateFormatted = date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("ru")))
            val timeFormatted = time.format(DateTimeFormatter.ofPattern("HH:mm"))

            val message = "Вы успешно записаны к мастеру $masterName на $dateFormatted в $timeFormatted, продолжительность процедуры $duration минут. Пожалуйста, не опаздывайте, так как в случае опоздания Ваша запись будет аннулирована."

            val cleanPhone = client.phone.replace(Regex("[^0-9]"), "")
            val whatsappUrl = "https://wa.me/$cleanPhone?text=${Uri.encode(message)}"
            val whatsappIntent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))

            _uiState.update {
                it.copy(
                    isSaving = false,
                    isSuccess = true,
                    whatsAppIntent = whatsappIntent
                )
            }
        }
    }

    fun saveDraftAndExit() {
        val state = _uiState.value
        val client = state.selectedClient
        val procedure = state.selectedProcedure
        val duration = state.durationMinutes.toIntOrNull() ?: 30

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            val masterUuid = sessionManager.getCurrentSession()?.let { it.masterUuid ?: it.userUuid } ?: ""

            if (client != null && procedure != null) {
                val draftSchedule = ScheduleEntity(
                    masterUuid = masterUuid,
                    clientUuid = client.uuid,
                    procedureUuid = procedure.uuid,
                    date = date,
                    time = time,
                    duration = duration,
                    status = "Draft",
                    isSynced = false
                )
                scheduleRepository.saveSchedule(draftSchedule)
            }

            _uiState.update {
                it.copy(
                    isSaving = false,
                    isSuccess = true,
                    whatsAppIntent = null
                )
            }
        }
    }
}
