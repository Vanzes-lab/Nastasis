package com.nastasis.ui.procedure

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.ProcedureDao
import com.nastasis.data.local.entity.ProcedureEntity
import com.nastasis.data.sync.SessionState
import com.nastasis.data.sync.SyncTrigger
import com.nastasis.data.sync.UserSessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProceduresViewModel @Inject constructor(
    private val sessionManager: UserSessionManager,
    private val procedureDao: ProcedureDao,
    private val syncTrigger: SyncTrigger
) : ViewModel() {

    private val masterUuidFlow: Flow<String> = sessionManager.sessionState
        .filterIsInstance<SessionState.Authenticated>()
        .map { it.session.masterUuid ?: it.session.userUuid }

    val procedures: StateFlow<List<ProcedureEntity>> = masterUuidFlow.flatMapLatest { masterUuid ->
        if (masterUuid.isBlank()) flowOf(emptyList()) else procedureDao.getActiveByMasterUuid(masterUuid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveProcedure(
        existingUuid: String?,
        name: String,
        description: String,
        price: Double,
        duration: Int
    ) {
        viewModelScope.launch {
            val masterUuid = sessionManager.getCurrentSession()?.let { it.masterUuid ?: it.userUuid } ?: return@launch
            val procedure = ProcedureEntity(
                uuid = existingUuid ?: UUID.randomUUID().toString(),
                id = null,
                masterUuid = masterUuid,
                name = name.trim(),
                description = description.trim(),
                price = price,
                duration = duration,
                timeStamp = System.currentTimeMillis(),
                isSynced = false
            )
            procedureDao.insertOrUpdate(procedure)
            syncTrigger.requestSync()
        }
    }

    fun deleteProcedure(procedure: ProcedureEntity) {
        viewModelScope.launch {
            procedureDao.softDeleteByUuid(procedure.uuid)
            syncTrigger.requestSync()
        }
    }
}
