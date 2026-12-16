package com.nastasis.data.repository

import com.nastasis.data.local.dao.ScheduleDao
import com.nastasis.data.local.entity.ScheduleEntity
import com.nastasis.data.remote.PocketBaseApi
import com.nastasis.data.remote.mapper.parseIsoToEpochMs
import com.nastasis.data.remote.mapper.toDto
import com.nastasis.data.sync.SyncTrigger
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScheduleRepositoryImpl @Inject constructor(
    private val scheduleDao: ScheduleDao,
    private val api: PocketBaseApi,
    private val syncTrigger: SyncTrigger
) : ScheduleRepository {

    override fun getSchedulesForMaster(masterUuid: String): Flow<List<ScheduleEntity>> {
        return scheduleDao.getActiveByMasterUuid(masterUuid)
    }

    override fun getSchedulesForClient(clientUuid: String): Flow<List<ScheduleEntity>> {
        return scheduleDao.getActiveByClientUuid(clientUuid)
    }

    override fun getSchedulesForMasterAndDate(
        masterUuid: String,
        date: LocalDate
    ): Flow<List<ScheduleEntity>> {
        return scheduleDao.getActiveByMasterAndDate(masterUuid, date)
    }

    override suspend fun getScheduleByUuid(uuid: String): ScheduleEntity? {
        return scheduleDao.getByUuid(uuid)
    }

    override suspend fun getScheduleByServerId(id: String): ScheduleEntity? {
        return scheduleDao.getByServerId(id)
    }

    override suspend fun saveSchedule(schedule: ScheduleEntity) {
        val updatedSchedule = schedule.copy(
            timeStamp = System.currentTimeMillis(),
            isSynced = false
        )
        scheduleDao.insertOrUpdate(updatedSchedule)
        syncTrigger.requestSync()
    }

    override suspend fun checkTimeConflict(
        masterUuid: String,
        date: LocalDate,
        startTime: LocalTime,
        durationMinutes: Int,
        excludeScheduleUuid: String?
    ): Boolean {
        val endTime = startTime.plusMinutes(durationMinutes.toLong())
        val conflicts = scheduleDao.getConflictingSchedules(
            masterUuid = masterUuid,
            date = date,
            startTime = startTime,
            endTime = endTime,
            excludeScheduleUuid = excludeScheduleUuid
        )
        return conflicts.isNotEmpty()
    }

    override suspend fun cancelSchedule(
        scheduleUuid: String,
        reason: String,
        isCancelledByMaster: Boolean
    ): Boolean {
        val schedule = scheduleDao.getByUuid(scheduleUuid) ?: return false
        val updatedSchedule = if (isCancelledByMaster) {
            schedule.copy(
                status = "Cancelled",
                masterCancelReason = reason,
                timeStamp = System.currentTimeMillis(),
                isSynced = false
            )
        } else {
            schedule.copy(
                status = "Cancelled",
                clientCancelReason = reason,
                timeStamp = System.currentTimeMillis(),
                isSynced = false
            )
        }
        scheduleDao.insertOrUpdate(updatedSchedule)
        syncTrigger.requestSync()
        return true
    }

    override suspend fun cancelScheduleWithServer(
        scheduleUuid: String,
        reason: String,
        isCancelledByMaster: Boolean
    ): Result<Unit> = runCatching {
        val schedule = scheduleDao.getByUuid(scheduleUuid) ?: throw IllegalStateException("Запись не найдена")

        val updatedSchedule = if (isCancelledByMaster) {
            schedule.copy(
                status = "Cancelled",
                masterCancelReason = reason.trim(),
                timeStamp = System.currentTimeMillis(),
                isSynced = false
            )
        } else {
            schedule.copy(
                status = "Cancelled",
                clientCancelReason = reason.trim(),
                timeStamp = System.currentTimeMillis(),
                isSynced = false
            )
        }

        val dto = updatedSchedule.toDto()

        val responseDto = try {
            if (!updatedSchedule.id.isNullOrBlank()) {
                api.updateSchedule(updatedSchedule.id, dto)
            } else {
                api.createSchedule(dto)
            }
        } catch (e: Exception) {
            scheduleDao.insertOrUpdate(updatedSchedule)
            syncTrigger.requestSync()
            throw e
        }

        val serverTimeStamp = parseIsoToEpochMs(responseDto.updated)
        val serverId = responseDto.id ?: updatedSchedule.id ?: ""

        val syncedSchedule = updatedSchedule.copy(
            id = serverId,
            timeStamp = serverTimeStamp,
            isSynced = true
        )
        scheduleDao.insertOrUpdate(syncedSchedule)
        syncTrigger.requestSync()
    }

    override suspend fun getChangedSchedulesSince(timeStamp: Long): List<ScheduleEntity> {
        return scheduleDao.getUpdatedSince(timeStamp)
    }

    override suspend fun getUnsyncedSchedules(): List<ScheduleEntity> {
        return scheduleDao.getUnsynced()
    }

    override suspend fun markSchedulesAsSynced(uuids: List<String>) {
        if (uuids.isNotEmpty()) {
            scheduleDao.markAsSynced(uuids)
        }
    }

    override suspend fun syncWithServer(serverSchedules: List<ScheduleEntity>) {
        val syncedSchedules = serverSchedules.map { it.copy(isSynced = true) }
        scheduleDao.insertOrUpdateAll(syncedSchedules)
    }
}
