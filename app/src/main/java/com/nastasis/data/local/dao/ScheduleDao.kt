package com.nastasis.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nastasis.data.local.entity.ScheduleEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

@Dao
interface ScheduleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(schedule: ScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAll(schedules: List<ScheduleEntity>)

    @Query("SELECT * FROM schedules WHERE isDeleted = 0")
    fun getAllActive(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE masterUuid = :masterUuid AND isDeleted = 0 ORDER BY date DESC, time DESC")
    fun getActiveByMasterUuid(masterUuid: String): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE clientUuid = :clientUuid AND isDeleted = 0 ORDER BY date DESC, time DESC")
    fun getActiveByClientUuid(clientUuid: String): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE masterUuid = :masterUuid AND date = :date AND isDeleted = 0 ORDER BY time ASC")
    fun getActiveByMasterAndDate(masterUuid: String, date: LocalDate): Flow<List<ScheduleEntity>>

    @Query("""
        SELECT * FROM schedules 
        WHERE masterUuid = :masterUuid 
          AND date = :date 
          AND isDeleted = 0 
          AND status != 'Cancelled'
          AND (:excludeScheduleUuid IS NULL OR uuid != :excludeScheduleUuid)
          AND (
              (time < :endTime AND time >= :startTime) OR
              (time <= :startTime AND time > :startTime)
          )
    """)
    suspend fun getConflictingSchedules(
        masterUuid: String,
        date: LocalDate,
        startTime: LocalTime,
        endTime: LocalTime,
        excludeScheduleUuid: String? = null
    ): List<ScheduleEntity>

    @Query("SELECT * FROM schedules WHERE uuid = :uuid AND isDeleted = 0")
    suspend fun getByUuid(uuid: String): ScheduleEntity?

    @Query("SELECT * FROM schedules WHERE id = :id AND isDeleted = 0")
    suspend fun getByServerId(id: String): ScheduleEntity?

    @Query("SELECT * FROM schedules WHERE timeStamp > :timeStamp")
    suspend fun getUpdatedSince(timeStamp: Long): List<ScheduleEntity>

    @Query("SELECT MAX(timeStamp) FROM schedules WHERE isSynced = 1")
    suspend fun getMaxTimeStamp(): Long?

    @Query("SELECT * FROM schedules WHERE isSynced = 0")
    suspend fun getUnsynced(): List<ScheduleEntity>

    @Query("UPDATE schedules SET isSynced = 1 WHERE uuid IN (:uuids)")
    suspend fun markAsSynced(uuids: List<String>)

    @Query("UPDATE schedules SET id = :serverId, timeStamp = :serverTimeStamp, isSynced = 1 WHERE uuid = :uuid")
    suspend fun updateServerSyncInfo(uuid: String, serverId: String, serverTimeStamp: Long)

    @Query("UPDATE schedules SET isDeleted = 1, isSynced = 0, timeStamp = :updatedTimeStamp WHERE uuid = :uuid")
    suspend fun softDeleteByUuid(uuid: String, updatedTimeStamp: Long = System.currentTimeMillis())
}
