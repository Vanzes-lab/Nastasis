package com.nastasis.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nastasis.data.local.entity.MasterScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MasterScheduleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(schedule: MasterScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAll(schedules: List<MasterScheduleEntity>)

    @Query("SELECT * FROM master_schedules WHERE isDeleted = 0")
    fun getAllActive(): Flow<List<MasterScheduleEntity>>

    @Query("SELECT * FROM master_schedules WHERE masterUuid = :masterUuid AND isDeleted = 0")
    fun getActiveByMasterUuid(masterUuid: String): Flow<List<MasterScheduleEntity>>

    @Query("SELECT * FROM master_schedules WHERE masterUuid = :masterUuid AND dayOfWeek = :dayOfWeek AND isDeleted = 0")
    suspend fun getByMasterAndDay(masterUuid: String, dayOfWeek: Int): MasterScheduleEntity?

    @Query("SELECT * FROM master_schedules WHERE uuid = :uuid AND isDeleted = 0")
    suspend fun getByUuid(uuid: String): MasterScheduleEntity?

    @Query("SELECT * FROM master_schedules WHERE timeStamp > :timeStamp")
    suspend fun getUpdatedSince(timeStamp: Long): List<MasterScheduleEntity>

    @Query("SELECT MAX(timeStamp) FROM master_schedules")
    suspend fun getMaxTimeStamp(): Long?

    @Query("SELECT * FROM master_schedules WHERE isSynced = 0")
    suspend fun getUnsynced(): List<MasterScheduleEntity>

    @Query("UPDATE master_schedules SET isSynced = 1 WHERE uuid IN (:uuids)")
    suspend fun markAsSynced(uuids: List<String>)

    @Query("UPDATE master_schedules SET id = :serverId, timeStamp = :serverTimeStamp, isSynced = 1 WHERE uuid = :uuid")
    suspend fun updateServerSyncInfo(uuid: String, serverId: String, serverTimeStamp: Long)

    @Query("UPDATE master_schedules SET isDeleted = 1, isSynced = 0, timeStamp = :updatedTimeStamp WHERE uuid = :uuid")
    suspend fun softDeleteByUuid(uuid: String, updatedTimeStamp: Long = System.currentTimeMillis())
}
