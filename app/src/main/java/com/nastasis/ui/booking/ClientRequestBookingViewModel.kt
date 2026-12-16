package com.nastasis.ui.booking

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.dao.MasterDao
import com.nastasis.data.local.dao.RequestToBookDao
import com.nastasis.data.local.entity.RequestToBookEntity
import com.nastasis.data.sync.SyncTrigger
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

data class ClientRequestBookingUiState(
    val messageText: String = "",
    val isSending: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false,
    val whatsAppIntent: Intent? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ClientRequestBookingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sessionManager: UserSessionManager,
    private val masterDao: MasterDao,
    private val clientDao: ClientDao,
    private val requestToBookDao: RequestToBookDao,
    private val syncTrigger: SyncTrigger
) : ViewModel() {

    val date: LocalDate = LocalDate.parse(savedStateHandle.get<String>("date") ?: LocalDate.now().toString())
    val time: LocalTime = LocalTime.parse(savedStateHandle.get<String>("time") ?: "09:00")

    private val _uiState = MutableStateFlow(ClientRequestBookingUiState())
    val uiState: StateFlow<ClientRequestBookingUiState> = _uiState.asStateFlow()

    fun onMessageTextChanged(text: String) {
        _uiState.update { it.copy(messageText = text, error = null) }
    }

    fun resetForm() {
        _uiState.update { it.copy(messageText = "", error = null) }
    }

    fun sendRequest() {
        val message = _uiState.value.messageText.trim()
        if (message.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, error = null) }
            val session = sessionManager.getCurrentSession() ?: return@launch
            val clientUuid = session.userUuid
            val masterUuid = session.masterUuid ?: ""

            val requestEntity = RequestToBookEntity(
                masterUuid = masterUuid,
                clientUuid = clientUuid,
                direction = "cTOm",
                messageText = message,
                date = date,
                time = time,
                status = "Sent",
                isSynced = false
            )
            requestToBookDao.insertOrUpdate(requestEntity)
            syncTrigger.requestSync()

            val client = clientDao.getByUuid(clientUuid)
            val master = masterDao.getByUuid(masterUuid)
            val clientName = if (client != null) "${client.firstName} ${client.lastName}".trim() else "Клиент"

            val dateFormatted = date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("ru")))
            val timeFormatted = time.format(DateTimeFormatter.ofPattern("HH:mm"))

            val whatsappMessage = "Клиент $clientName хочет записаться на $dateFormatted в $timeFormatted. Сообщение от клиента: \"$message\""

            val masterPhone = master?.phone ?: ""
            val cleanPhone = masterPhone.replace(Regex("[^0-9]"), "")
            val whatsappUrl = "https://wa.me/$cleanPhone?text=${Uri.encode(whatsappMessage)}"
            val whatsappIntent = Intent(Intent.ACTION_VIEW, Uri.parse(whatsappUrl))

            _uiState.update {
                it.copy(
                    isSending = false,
                    isSuccess = true,
                    whatsAppIntent = whatsappIntent
                )
            }
        }
    }

    fun saveDraftAndExit() {
        val message = _uiState.value.messageText.trim()
        viewModelScope.launch {
            if (message.isNotBlank()) {
                val session = sessionManager.getCurrentSession()
                if (session != null) {
                    val clientUuid = session.userUuid
                    val masterUuid = session.masterUuid ?: ""

                    val draftEntity = RequestToBookEntity(
                        masterUuid = masterUuid,
                        clientUuid = clientUuid,
                        direction = "cTOm",
                        messageText = message,
                        date = date,
                        time = time,
                        status = "Draft",
                        isSynced = false
                    )
                    requestToBookDao.insertOrUpdate(draftEntity)
                    syncTrigger.requestSync()
                }
            }

            _uiState.update {
                it.copy(
                    isSending = false,
                    isSuccess = true,
                    whatsAppIntent = null
                )
            }
        }
    }
}
