package com.nastasis.data.sync

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncManager: SyncManager,
    private val syncStatusManager: SyncStatusManager,
    private val sessionManager: UserSessionManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Log.d("SYNC_WORKER", "doWork started")
        syncStatusManager.setStatus(SyncStatus.Loading)

        val session = sessionManager.getCurrentSession()
        if (session == null) {
            syncStatusManager.setStatus(SyncStatus.Idle)
            return Result.success()
        }

        return try {
            syncManager.performSync()
            syncStatusManager.setStatus(SyncStatus.Success)
            Result.success()
        } catch (e: Exception) {
            Log.e("SYNC_WORKER", "Sync failed: ${e.message}\n${e.stackTraceToString()}")
            syncStatusManager.setStatus(SyncStatus.Error(e.localizedMessage ?: "Sync error"))
            Result.retry()
        }
    }
}
