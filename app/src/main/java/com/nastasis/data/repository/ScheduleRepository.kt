package com.nastasis.data.repository

import com.nastasis.data.local.entity.ScheduleEntity
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow

interface ScheduleRepository {
    fun getSchedulesForMaster(masterUuid: String): Flow<List<ScheduleEntity>>
    fun getSchedulesForClient(clientUuid: String): Flow<List<ScheduleEntity>>
    fun getSchedulesForMasterAndDate(masterUuid: String, date: LocalDate): Flow<List<ScheduleEntity>>
    suspend fun getScheduleByUuid(uuid: String): ScheduleEntity?
    suspend fun getScheduleByServerId(id: String): ScheduleEntity?
    suspend fun saveSchedule(schedule: ScheduleEntity)
    suspend fun checkTimeConflict(
        masterUuid: String,
        date: LocalDate,
        startTime: LocalTime,
        durationMinutes: Int,
        excludeScheduleUuid: String? = null
    ): Boolean
    suspend fun cancelSchedule(
        scheduleUuid: String,
        reason: String,
        isCancelledByMaster: Boolean
    ): Boolean
    suspend fun cancelScheduleWithServer(
        scheduleUuid: String,
        reason: String,
        isCancelledByMaster: Boolean
    ): Result<Unit>
    suspend fun getChangedSchedulesSince(timeStamp: Long): List<ScheduleEntity>
    suspend fun getUnsyncedSchedules(): List<ScheduleEntity>
    suspend fun markSchedulesAsSynced(uuids: List<String>)
    suspend fun syncWithServer(serverSchedules: List<ScheduleEntity>)
}
