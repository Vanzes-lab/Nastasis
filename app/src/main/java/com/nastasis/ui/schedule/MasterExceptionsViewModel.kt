package com.nastasis.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.MasterScheduleExceptionDao
import com.nastasis.data.local.entity.MasterScheduleExceptionEntity
import com.nastasis.data.sync.SessionState
import com.nastasis.data.sync.SyncTrigger
import com.nastasis.data.sync.UserSessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MasterExceptionsViewModel @Inject constructor(
    private val sessionManager: UserSessionManager,
    private val exceptionDao: MasterScheduleExceptionDao,
    private val syncTrigger: SyncTrigger
) : ViewModel() {

    private val masterUuidFlow: Flow<String> = sessionManager.sessionState
        .filterIsInstance<SessionState.Authenticated>()
        .map { it.session.masterUuid ?: it.session.userUuid }

    val exceptions: StateFlow<List<MasterScheduleExceptionEntity>> = masterUuidFlow.flatMapLatest { masterUuid ->
        if (masterUuid.isBlank()) flowOf(emptyList()) else exceptionDao.getActiveByMasterUuid(masterUuid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addException(
        date: LocalDate,
        isDayOff: Boolean,
        startTime: LocalTime?,
        endTime: LocalTime?,
        reason: String?
    ) {
        viewModelScope.launch {
            val masterUuid = sessionManager.getCurrentSession()?.let { it.masterUuid ?: it.userUuid } ?: return@launch
            val exception = MasterScheduleExceptionEntity(
                uuid = UUID.randomUUID().toString(),
                id = null,
                masterUuid = masterUuid,
                exceptionDate = date,
                isDayOff = isDayOff,
                startTime = startTime,
                endTime = endTime,
                reason = reason?.trim(),
                timeStamp = System.currentTimeMillis(),
                isSynced = false
            )
            exceptionDao.insertOrUpdate(exception)
            syncTrigger.requestSync()
        }
    }

    fun deleteException(exception: MasterScheduleExceptionEntity) {
        viewModelScope.launch {
            exceptionDao.softDeleteByUuid(exception.uuid)
            syncTrigger.requestSync()
        }
    }
}
