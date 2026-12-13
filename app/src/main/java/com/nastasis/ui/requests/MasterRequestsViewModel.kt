package com.nastasis.ui.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.dao.RequestToBookDao
import com.nastasis.data.sync.SessionState
import com.nastasis.data.sync.UserSessionManager
import com.nastasis.ui.requests.model.RequestUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MasterRequestsViewModel @Inject constructor(
    private val sessionManager: UserSessionManager,
    private val requestToBookDao: RequestToBookDao,
    private val clientDao: ClientDao
) : ViewModel() {

    private val masterUuidFlow: Flow<String> = sessionManager.sessionState
        .filterIsInstance<SessionState.Authenticated>()
        .map { it.session.masterUuid ?: it.session.userUuid }

    val requests: StateFlow<List<RequestUiModel>> = masterUuidFlow.flatMapLatest { masterUuid ->
        if (masterUuid.isBlank()) {
            flowOf(emptyList())
        } else {
            combine(
                requestToBookDao.getRootRequestsForMaster(masterUuid),
                clientDao.getActiveByMasterUuid(masterUuid)
            ) { rootRequests, clients ->
                val clientsMap = clients.associateBy { it.uuid }
                rootRequests.map { req ->
                    val client = clientsMap[req.clientUuid]
                    val clientName = if (client != null) "${client.firstName} ${client.lastName}" else "Клиент"
                    RequestUiModel(
                        request = req,
                        clientName = clientName
                    )
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
}
