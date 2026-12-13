package com.nastasis.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import retrofit2.HttpException
import java.io.IOException

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val syncManager: SyncManager,
    private val syncStatusManager: SyncStatusManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            syncStatusManager.updateStatus(SyncStatus.Loading)

            syncManager.performSync()

            syncStatusManager.updateStatus(SyncStatus.Success)
            Result.success()
        } catch (e: IOException) {
            syncStatusManager.updateStatus(SyncStatus.Offline)
            if (runAttemptCount < 10) {
                Result.retry()
            } else {
                syncStatusManager.updateStatus(SyncStatus.Error("Ошибка сети после 10 попыток: ${e.localizedMessage}"))
                Result.failure()
            }
        } catch (e: HttpException) {
            val code = e.code()
            if (code == 401) {
                syncStatusManager.updateStatus(SyncStatus.Error("Ошибка авторизации (401)"))
                Result.failure()
            } else if (code in 500..599) {
                syncStatusManager.updateStatus(SyncStatus.Error("Ошибка сервера ($code)"))
                if (runAttemptCount < 10) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            } else {
                syncStatusManager.updateStatus(SyncStatus.Error("Ошибка запроса ($code): ${e.message()}"))
                Result.failure()
            }
        } catch (e: Exception) {
            syncStatusManager.updateStatus(SyncStatus.Error("Неизвестная ошибка: ${e.localizedMessage}"))
            Result.failure()
        }
    }
}
