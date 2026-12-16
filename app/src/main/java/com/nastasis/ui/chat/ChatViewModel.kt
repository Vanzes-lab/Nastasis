package com.nastasis.ui.chat

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.*
import com.nastasis.data.local.entity.ClientEntity
import com.nastasis.data.local.entity.MasterEntity
import com.nastasis.data.local.entity.ProcedureEntity
import com.nastasis.data.local.entity.RequestToBookEntity
import com.nastasis.data.local.entity.ScheduleEntity
import com.nastasis.data.repository.ScheduleRepository
import com.nastasis.data.sync.SessionState
import com.nastasis.data.sync.SyncTrigger
import com.nastasis.data.sync.UserRole
import com.nastasis.data.sync.UserSessionManager
import com.nastasis.ui.requests.model.ChatAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class ChatUiState(
    val messageInput: String = "",
    val rejectReasonText: String = "",
    val customDurationMinutes: String = "",
    val selectedProceduresForAccept: List<ProcedureEntity> = emptyList(),
    val showAcceptDialog: Boolean = false,
    val showRejectDialog: Boolean = false,
    val isSending: Boolean = false,
    val error: String? = null,
    val whatsAppIntent: Intent? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sessionManager: UserSessionManager,
    private val requestToBookDao: RequestToBookDao,
    private val clientDao: ClientDao,
    private val masterDao: MasterDao,
    private val procedureDao: ProcedureDao,
    private val scheduleDao: ScheduleDao,
    private val scheduleRepository: ScheduleRepository,
    private val syncTrigger: SyncTrigger
) : ViewModel() {

    val requestUuid: String = checkNotNull(savedStateHandle["requestUuid"])

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    val currentRole: StateFlow<UserRole?> = sessionManager.sessionState
        .map { if (it is SessionState.Authenticated) it.session.userRole else null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val masterUuidFlow: Flow<String> = sessionManager.sessionState
        .filterIsInstance<SessionState.Authenticated>()
        .map { it.session.masterUuid ?: it.session.userUuid }

    val chatMessages: StateFlow<List<RequestToBookEntity>> = requestToBookDao
        .getChatThread(requestUuid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val client: StateFlow<ClientEntity?> = chatMessages.flatMapLatest { messages ->
        val rootRequest = messages.firstOrNull { it.parentRequestUuid == null } ?: messages.firstOrNull()
        if (rootRequest != null) {
            flow { emit(clientDao.getByUuid(rootRequest.clientUuid)) }
        } else flowOf<ClientEntity?>(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val master: StateFlow<MasterEntity?> = chatMessages.flatMapLatest { messages ->
        val rootRequest = messages.firstOrNull { it.parentRequestUuid == null } ?: messages.firstOrNull()
        if (rootRequest != null) {
            flow { emit(masterDao.getByUuid(rootRequest.masterUuid)) }
        } else flowOf<MasterEntity?>(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val masterProcedures: StateFlow<List<ProcedureEntity>> = masterUuidFlow.flatMapLatest { masterUuid ->
        if (masterUuid.isBlank()) flowOf(emptyList()) else procedureDao.getActiveByMasterUuid(masterUuid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onMessageInputChanged(text: String) { _uiState.update { it.copy(messageInput = text, error = null) } }
    fun onRejectReasonChanged(text: String) { _uiState.update { it.copy(rejectReasonText = text, error = null) } }
    fun showRejectDialog(show: Boolean) { _uiState.update { it.copy(showRejectDialog = show, rejectReasonText = "", error = null) } }

    fun showAcceptDialog(show: Boolean) {
        _uiState.update {
            it.copy(
                showAcceptDialog = show,
                selectedProceduresForAccept = emptyList(),
                customDurationMinutes = "",
                error = null
            )
        }
    }

    fun toggleAcceptProcedure(procedure: ProcedureEntity) {
        _uiState.update { state ->
            val currentSelected = state.selectedProceduresForAccept.toMutableList()
            if (currentSelected.any { it.uuid == procedure.uuid }) {
                currentSelected.removeAll { it.uuid == procedure.uuid }
            } else {
                currentSelected.add(procedure)
            }

            val totalDuration = currentSelected.sumOf { it.duration }
            state.copy(
                selectedProceduresForAccept = currentSelected,
                customDurationMinutes = if (totalDuration > 0) totalDuration.toString() else ""
            )
        }
    }

    fun onAcceptDurationChanged(durationStr: String) {
        _uiState.update { it.copy(customDurationMinutes = durationStr) }
    }

    fun sendMessage(action: ChatAction) {
        val rootRequest = chatMessages.value.firstOrNull { it.parentRequestUuid == null }
            ?: chatMessages.value.firstOrNull()
            ?: return

        val role = currentRole.value ?: UserRole.MASTER
        val direction = if (role == UserRole.MASTER) "mTOc" else "cTOm"

        when (action) {
            ChatAction.REPLY -> {
                val text = _uiState.value.messageInput.trim()
                if (text.isBlank()) return

                viewModelScope.launch {
                    _uiState.update { it.copy(isSending = true) }
                    saveReplyMessage(rootRequest, text, direction, null, null)
                    _uiState.update { it.copy(isSending = false, messageInput = "") }
                }
            }
            ChatAction.REJECT -> {
                val reason = _uiState.value.rejectReasonText.trim()
                if (reason.length < 20) {
                    _uiState.update { it.copy(error = "Причина отмены должна содержать минимум 20 символов (сейчас ${reason.length})") }
                    return
                }

                viewModelScope.launch {
                    _uiState.update { it.copy(isSending = true) }
                    requestToBookDao.updateStatus(rootRequest.uuid, "Rejected", reason)
                    saveReplyMessage(
                        rootRequest = rootRequest,
                        text = "Запрос отклонён. Причина: $reason",
                        direction = direction,
                        status = "Rejected",
                        rejectReason = reason
                    )
                    _uiState.update { it.copy(isSending = false, showRejectDialog = false) }
                }
            }
            ChatAction.ACCEPT -> {
                val selectedProcedures = _uiState.value.selectedProceduresForAccept
                if (selectedProcedures.isEmpty()) {
                    _uiState.update { it.copy(error = "Выберите хотя бы одну процедуру") }
                    return
                }

                val duration = _uiState.value.customDurationMinutes.toIntOrNull()
                    ?: selectedProcedures.sumOf { it.duration }

                if (duration <= 0) {
                    _uiState.update { it.copy(error = "Укажите корректную длительность записи") }
                    return
                }

                viewModelScope.launch {
                    _uiState.update { it.copy(isSending = true) }

                    val isConflict = scheduleRepository.checkTimeConflict(
                        masterUuid = rootRequest.masterUuid,
                        date = rootRequest.date,
                        startTime = rootRequest.time,
                        durationMinutes = duration
                    )

                    if (isConflict) {
                        _uiState.update { it.copy(isSending = false, error = "Выбранное время уже занято другой записью") }
                        return@launch
                    }

                    val procedureNames = selectedProcedures.joinToString(", ") { it.name }
                    val newSchedule = ScheduleEntity(
                        uuid = UUID.randomUUID().toString(),
                        id = null,
                        masterUuid = rootRequest.masterUuid,
                        clientUuid = rootRequest.clientUuid,
                        date = rootRequest.date,
                        time = rootRequest.time,
                        duration = duration,
                        procedureUuids = selectedProcedures.map { it.uuid },
                        status = "Active",
                        timeStamp = System.currentTimeMillis(),
                        isSynced = false
                    )
                    scheduleRepository.saveSchedule(newSchedule)

                    requestToBookDao.updateStatus(rootRequest.uuid, "Accepted", null)

                    val acceptText = "Заявка принята! Вы записаны на $procedureNames. Дата: ${rootRequest.date}, время: ${rootRequest.time}."
                    saveReplyMessage(
                        rootRequest = rootRequest,
                        text = acceptText,
                        direction = direction,
                        status = "Accepted",
                        rejectReason = null
                    )

                    val clientObj = client.value
                    val clientPhone = clientObj?.phone ?: ""
                    val cleanPhone = clientPhone.replace(Regex("[^0-9]"), "")

                    val dateFormatted = rootRequest.date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("ru")))
                    val timeFormatted = rootRequest.time.format(DateTimeFormatter.ofPattern("HH:mm"))

                    val whatsAppMsg = "Вы записаны на $dateFormatted в $timeFormatted на процедуру: $procedureNames"
                    val whatsappUrl = "https://wa.me/$cleanPhone?text=${Uri.encode(whatsAppMsg)}"
                    val whatsappIntent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))

                    _uiState.update {
                        it.copy(
                            isSending = false,
                            showAcceptDialog = false,
                            whatsAppIntent = whatsappIntent
                        )
                    }
                }
            }
        }
    }

    private suspend fun saveReplyMessage(
        rootRequest: RequestToBookEntity,
        text: String,
        direction: String,
        status: String?,
        rejectReason: String?
    ) {
        val reply = RequestToBookEntity(
            uuid = UUID.randomUUID().toString(),
            id = null,
            parentRequestUuid = rootRequest.uuid,
            masterUuid = rootRequest.masterUuid,
            clientUuid = rootRequest.clientUuid,
            date = rootRequest.date,
            time = rootRequest.time,
            procedureUuids = rootRequest.procedureUuids,
            messageText = text,
            status = status ?: rootRequest.status,
            rejectReason = rejectReason,
            direction = direction,
            timeStamp = System.currentTimeMillis(),
            isSynced = false
        )
        requestToBookDao.insertOrUpdate(reply)
        syncTrigger.requestSync()
    }
}
