package com.nastasis.data.repository

import com.nastasis.data.local.dao.ScheduleDao
import com.nastasis.data.local.entity.ScheduleEntity
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScheduleRepositoryImpl @Inject constructor(
    private val scheduleDao: ScheduleDao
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
        // Локальное добавление/обновление маркируется isSynced = false
        val updatedSchedule = schedule.copy(
            timeStamp = System.currentTimeMillis(),
            isSynced = false
        )
        scheduleDao.insertOrUpdate(updatedSchedule)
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
        return true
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
        // Серверные записи сохраняются с isSynced = true
        val syncedSchedules = serverSchedules.map { it.copy(isSynced = true) }
        scheduleDao.insertOrUpdateAll(syncedSchedules)
    }
}
