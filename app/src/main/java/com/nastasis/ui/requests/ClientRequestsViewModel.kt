package com.nastasis.ui.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.MasterDao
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
class ClientRequestsViewModel @Inject constructor(
    private val sessionManager: UserSessionManager,
    private val requestToBookDao: RequestToBookDao,
    private val masterDao: MasterDao
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow("ALL")
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    private val clientUuidFlow: Flow<String> = sessionManager.sessionState
        .filterIsInstance<SessionState.Authenticated>()
        .map { it.session.userUuid }

    val requests: StateFlow<List<RequestUiModel>> = combine(
        clientUuidFlow,
        _selectedFilter
    ) { clientUuid, filter ->
        Pair(clientUuid, filter)
    }.flatMapLatest { (clientUuid, filter) ->
        if (clientUuid.isBlank()) {
            flowOf(emptyList())
        } else {
            combine(
                requestToBookDao.getRootRequestsForClient(clientUuid),
                masterDao.getAllActive()
            ) { rootRequests, masters ->
                val mastersMap = masters.associateBy { it.uuid }
                val filteredRequests = when (filter) {
                    "Sent" -> rootRequests.filter { it.status == "Sent" }
                    "Responded" -> rootRequests.filter { it.status == "Responded" }
                    "Accepted" -> rootRequests.filter { it.status == "Accepted" }
                    "Rejected" -> rootRequests.filter { it.status == "Rejected" }
                    "Draft" -> rootRequests.filter { it.status == "Draft" }
                    else -> rootRequests
                }

                filteredRequests.map { req ->
                    val master = mastersMap[req.masterUuid]
                    val masterName = if (master != null) "${master.firstName} ${master.lastName}".trim() else "Мастер"
                    RequestUiModel(
                        request = req,
                        clientName = masterName
                    )
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun setFilter(filter: String) {
        _selectedFilter.value = filter
    }
}
