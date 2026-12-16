package com.nastasis.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nastasis.data.local.dao.MasterScheduleDao
import com.nastasis.data.local.entity.MasterScheduleEntity
import com.nastasis.data.sync.SessionState
import com.nastasis.data.sync.SyncTrigger
import com.nastasis.data.sync.UserSessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MasterScheduleViewModel @Inject constructor(
    private val sessionManager: UserSessionManager,
    private val masterScheduleDao: MasterScheduleDao,
    private val syncTrigger: SyncTrigger
) : ViewModel() {

    private val masterUuidFlow: Flow<String> = sessionManager.sessionState
        .filterIsInstance<SessionState.Authenticated>()
        .map { it.session.masterUuid ?: it.session.userUuid }

    private val _schedules = MutableStateFlow<List<MasterScheduleEntity>>(emptyList())
    val schedules: StateFlow<List<MasterScheduleEntity>> = _schedules.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isSuccess = MutableStateFlow(false)
    val isSuccess: StateFlow<Boolean> = _isSuccess.asStateFlow()

    init {
        viewModelScope.launch {
            masterUuidFlow.flatMapLatest { masterUuid ->
                if (masterUuid.isBlank()) flowOf(emptyList()) else masterScheduleDao.getActiveByMasterUuid(masterUuid)
            }.collect { existingList ->
                val masterUuid = sessionManager.getCurrentSession()?.let { it.masterUuid ?: it.userUuid } ?: ""
                val fullList = mutableListOf<MasterScheduleEntity>()
                val existingByDay = existingList.associateBy { it.dayOfWeek }

                for (day in 1..7) {
                    val existing = existingByDay[day]
                    if (existing != null) {
                        fullList.add(existing)
                    } else {
                        fullList.add(
                            MasterScheduleEntity(
                                uuid = UUID.randomUUID().toString(),
                                masterUuid = masterUuid,
                                dayOfWeek = day,
                                startTime = LocalTime.of(9, 0),
                                endTime = LocalTime.of(18, 0),
                                isDayOff = (day == 6 || day == 7),
                                timeStamp = System.currentTimeMillis(),
                                isSynced = false
                            )
                        )
                    }
                }
                _schedules.value = fullList
            }
        }
    }

    fun updateScheduleDay(
        dayOfWeek: Int,
        isDayOff: Boolean,
        startTime: LocalTime,
        endTime: LocalTime
    ) {
        _schedules.update { currentList ->
            currentList.map { item ->
                if (item.dayOfWeek == dayOfWeek) {
                    item.copy(
                        isDayOff = isDayOff,
                        startTime = startTime,
                        endTime = endTime,
                        timeStamp = System.currentTimeMillis(),
                        isSynced = false
                    )
                } else {
                    item
                }
            }
        }
    }

    fun saveAll() {
        viewModelScope.launch {
            _isSaving.value = true
            val updatedSchedules = _schedules.value.map {
                it.copy(timeStamp = System.currentTimeMillis(), isSynced = false)
            }
            masterScheduleDao.insertOrUpdateAll(updatedSchedules)
            syncTrigger.requestSync()
            _isSaving.value = false
            _isSuccess.value = true
        }
    }
}
