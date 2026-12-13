package com.nastasis.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nastasis.data.local.entity.ScheduleEntity
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(schedule: ScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAll(schedules: List<ScheduleEntity>)

    @Query("SELECT * FROM schedules WHERE isDeleted = 0")
    fun getAllActive(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE masterUuid = :masterUuid AND isDeleted = 0 ORDER BY date ASC, time ASC")
    fun getActiveByMasterUuid(masterUuid: String): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE clientUuid = :clientUuid AND isDeleted = 0 ORDER BY date ASC, time ASC")
    fun getActiveByClientUuid(clientUuid: String): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE masterUuid = :masterUuid AND date = :date AND isDeleted = 0 ORDER BY time ASC")
    fun getActiveByMasterAndDate(masterUuid: String, date: LocalDate): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE uuid = :uuid AND isDeleted = 0")
    suspend fun getByUuid(uuid: String): ScheduleEntity?

    @Query("SELECT * FROM schedules WHERE id = :id AND isDeleted = 0")
    suspend fun getByServerId(id: String): ScheduleEntity?

    @Query("SELECT * FROM schedules WHERE timeStamp > :timeStamp")
    suspend fun getUpdatedSince(timeStamp: Long): List<ScheduleEntity>

    @Query("SELECT MAX(timeStamp) FROM schedules")
    suspend fun getMaxTimeStamp(): Long?

    @Query("SELECT * FROM schedules WHERE isSynced = 0")
    suspend fun getUnsynced(): List<ScheduleEntity>

    @Query("UPDATE schedules SET isSynced = 1 WHERE uuid IN (:uuids)")
    suspend fun markAsSynced(uuids: List<String>)

    @Query("UPDATE schedules SET id = :serverId, timeStamp = :serverTimeStamp, isSynced = 1 WHERE uuid = :uuid")
    suspend fun updateServerSyncInfo(uuid: String, serverId: String, serverTimeStamp: Long)

    /**
     * Поиск пересечений активных записей для мастера на конкретную дату.
     * Запись перекрывается, если существующее время начала < нового времени окончания
     * И существующее время окончания > нового времени начала.
     */
    @Query("""
        SELECT * FROM schedules
        WHERE masterUuid = :masterUuid
          AND date = :date
          AND status = 'Active'
          AND isDeleted = 0
          AND (:excludeScheduleUuid IS NULL OR uuid != :excludeScheduleUuid)
          AND time < :endTime
          AND time(time, '+' || duration || ' minutes') > :startTime
    """)
    suspend fun getConflictingSchedules(
        masterUuid: String,
        date: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        excludeScheduleUuid: String? = null
    ): List<ScheduleEntity>

    @Query("UPDATE schedules SET isDeleted = 1, isSynced = 0, timeStamp = :updatedTimeStamp WHERE uuid = :uuid")
    suspend fun softDeleteByUuid(uuid: String, updatedTimeStamp: Long = System.currentTimeMillis())
}
