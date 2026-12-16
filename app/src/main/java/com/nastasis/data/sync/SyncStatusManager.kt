package com.nastasis.data.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SyncStatus {
    object Idle : SyncStatus
    object Loading : SyncStatus
    object Success : SyncStatus
    object Offline : SyncStatus
    data class Error(val message: String) : SyncStatus
}

@Singleton
class SyncStatusManager @Inject constructor() {
    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    fun updateStatus(status: SyncStatus) {
        _syncStatus.value = status
    }

    fun setStatus(status: SyncStatus) {
        _syncStatus.value = status
    }
}
