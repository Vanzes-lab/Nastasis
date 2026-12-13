package com.nastasis.ui.chat

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.dao.MasterDao
import com.nastasis.data.local.dao.ProcedureDao
import com.nastasis.data.local.dao.RequestToBookDao
import com.nastasis.data.local.entity.ClientEntity
import com.nastasis.data.local.entity.ProcedureEntity
import com.nastasis.data.local.entity.RequestToBookEntity
import com.nastasis.data.local.entity.ScheduleEntity
import com.nastasis.data.repository.ScheduleRepository
import com.nastasis.data.sync.SessionState
import com.nastasis.data.sync.UserSessionManager
import com.nastasis.ui.requests.model.ChatAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class ChatUiState(
    val messageInput: String = "",
    val rejectReasonText: String = "",
    val showRejectDialog: Boolean = false,
    val showAcceptDialog: Boolean = false,
    val selectedProceduresForAccept: List<ProcedureEntity> = emptyList(),
    val customDurationMinutes: String = "",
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
    private val masterDao: MasterDao,
    private val clientDao: ClientDao,
    private val procedureDao: ProcedureDao,
    private val scheduleRepository: ScheduleRepository
) : ViewModel() {

    val requestUuid: String = savedStateHandle.get<String>("requestUuid") ?: ""

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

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
        } else flowOf(null)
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
        _uiState.update { current ->
            val list = current.selectedProceduresForAccept.toMutableList()
            if (list.contains(procedure)) {
                list.remove(procedure)
            } else {
                list.add(procedure)
            }
            val totalDuration = list.sumOf { it.duration }
            current.copy(
                selectedProceduresForAccept = list,
                customDurationMinutes = if (totalDuration > 0) totalDuration.toString() else "",
                error = null
            )
        }
    }

    fun onAcceptDurationChanged(duration: String) {
        _uiState.update { it.copy(customDurationMinutes = duration, error = null) }
    }

    fun sendMessage(action: ChatAction) {
        val state = _uiState.value
        val messages = chatMessages.value
        val rootRequest = messages.firstOrNull { it.parentRequestUuid == null } ?: messages.firstOrNull() ?: return

        if (action == ChatAction.REJECT) {
            val reason = state.rejectReasonText.trim()
            if (reason.length < 20) {
                _uiState.update { it.copy(error = "Причина отказа должна содержать минимум 20 символов!") }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, error = null) }

            val masterUuid = sessionManager.getCurrentSession()?.let { it.masterUuid ?: it.userUuid } ?: rootRequest.masterUuid

            val statusText = when (action) {
                ChatAction.REPLY -> "Responded"
                ChatAction.ACCEPT -> "Accepted"
                ChatAction.REJECT -> "Rejected"
            }

            val textToSend = when (action) {
                ChatAction.REPLY -> state.messageInput.trim()
                ChatAction.ACCEPT -> if (state.messageInput.isNotBlank()) state.messageInput.trim() else "Запрос на запись принят!"
                ChatAction.REJECT -> "Запрос отклонен. Причина: ${state.rejectReasonText.trim()}"
            }

            if (action == ChatAction.ACCEPT) {
                val selectedProcedures = state.selectedProceduresForAccept
                val duration = state.customDurationMinutes.toIntOrNull() ?: selectedProcedures.sumOf { it.duration }

                // 1. Проверка пересечений во времени с итоговой суммарной длительностью
                val hasConflict = scheduleRepository.checkTimeConflict(
                    masterUuid = masterUuid,
                    date = rootRequest.date,
                    startTime = rootRequest.time,
                    durationMinutes = duration
                )

                if (hasConflict) {
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            error = "Выбранное время уже занято другой записью (длительность $duration мин)"
                        )
                    }
                    return@launch
                }

                // 2. Создание ScheduleEntity
                val schedule = ScheduleEntity(
                    masterUuid = masterUuid,
                    clientUuid = rootRequest.clientUuid,
                    procedureUuids = selectedProcedures.map { it.uuid },
                    date = rootRequest.date,
                    time = rootRequest.time,
                    duration = duration,
                    status = "Active",
                    isSynced = false
                )
                scheduleRepository.saveSchedule(schedule)

                // 3. Дочернее сообщение в чате
                val replyEntity = RequestToBookEntity(
                    masterUuid = masterUuid,
                    clientUuid = rootRequest.clientUuid,
                    procedureUuids = selectedProcedures.map { it.uuid },
                    direction = "mTOc",
                    messageText = textToSend,
                    date = rootRequest.date,
                    time = rootRequest.time,
                    status = statusText,
                    parentRequestUuid = requestUuid,
                    rejectReason = null,
                    isSynced = false
                )
                requestToBookDao.insertOrUpdate(replyEntity)

                // 4. Обновление статуса корневого запроса
                requestToBookDao.insertOrUpdate(
                    rootRequest.copy(status = statusText, timeStamp = System.currentTimeMillis(), isSynced = false)
                )

                val clientObj = client.value ?: clientDao.getByUuid(rootRequest.clientUuid)
                val master = masterDao.getByUuid(masterUuid)
                val masterName = if (master != null) "${master.firstName} ${master.lastName}".trim() else "мастеру"

                val dateFormatted = rootRequest.date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("ru")))
                val timeFormatted = rootRequest.time.format(DateTimeFormatter.ofPattern("HH:mm"))
                val procedureNames = selectedProcedures.joinToString(", ") { it.name }

                val whatsappMessage = "Вы успешно записаны к мастеру $masterName на $dateFormatted в $timeFormatted, процедуры: $procedureNames, продолжительность $duration минут. Пожалуйста, не опаздывайте, так как в случае опоздания Ваша запись будет аннулирована."

                val phone = clientObj?.phone ?: ""
                val cleanPhone = phone.replace(Regex("[^0-9]"), "")
                val whatsappUrl = "https://wa.me/$cleanPhone?text=${Uri.encode(whatsappMessage)}"
                val whatsappIntent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))

                _uiState.update {
                    it.copy(
                        isSending = false,
                        messageInput = "",
                        showAcceptDialog = false,
                        whatsAppIntent = whatsappIntent
                    )
                }
            } else {
                // REPLY или REJECT
                val replyEntity = RequestToBookEntity(
                    masterUuid = masterUuid,
                    clientUuid = rootRequest.clientUuid,
                    procedureUuids = emptyList(),
                    direction = "mTOc",
                    messageText = textToSend,
                    date = rootRequest.date,
                    time = rootRequest.time,
                    status = statusText,
                    parentRequestUuid = requestUuid,
                    rejectReason = if (action == ChatAction.REJECT) state.rejectReasonText.trim() else null,
                    isSynced = false
                )
                requestToBookDao.insertOrUpdate(replyEntity)

                requestToBookDao.insertOrUpdate(
                    rootRequest.copy(status = statusText, timeStamp = System.currentTimeMillis(), isSynced = false)
                )

                _uiState.update {
                    it.copy(
                        isSending = false,
                        messageInput = "",
                        showRejectDialog = false,
                        whatsAppIntent = null
                    )
                }
            }
        }
    }
}
