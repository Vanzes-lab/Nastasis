package com.nastasis.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nastasis.data.local.entity.MasterScheduleExceptionEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface MasterScheduleExceptionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(exception: MasterScheduleExceptionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAll(exceptions: List<MasterScheduleExceptionEntity>)

    @Query("SELECT * FROM master_schedule_exceptions WHERE isDeleted = 0")
    fun getAllActive(): Flow<List<MasterScheduleExceptionEntity>>

    @Query("SELECT * FROM master_schedule_exceptions WHERE masterUuid = :masterUuid AND isDeleted = 0")
    fun getActiveByMasterUuid(masterUuid: String): Flow<List<MasterScheduleExceptionEntity>>

    @Query("SELECT * FROM master_schedule_exceptions WHERE masterUuid = :masterUuid AND exceptionDate = :date AND isDeleted = 0")
    suspend fun getByMasterAndDate(masterUuid: String, date: LocalDate): MasterScheduleExceptionEntity?

    @Query("SELECT * FROM master_schedule_exceptions WHERE uuid = :uuid AND isDeleted = 0")
    suspend fun getByUuid(uuid: String): MasterScheduleExceptionEntity?

    @Query("SELECT * FROM master_schedule_exceptions WHERE timeStamp > :timeStamp")
    suspend fun getUpdatedSince(timeStamp: Long): List<MasterScheduleExceptionEntity>

    @Query("SELECT MAX(timeStamp) FROM master_schedule_exceptions")
    suspend fun getMaxTimeStamp(): Long?

    @Query("SELECT * FROM master_schedule_exceptions WHERE isSynced = 0")
    suspend fun getUnsynced(): List<MasterScheduleExceptionEntity>

    @Query("UPDATE master_schedule_exceptions SET isSynced = 1 WHERE uuid IN (:uuids)")
    suspend fun markAsSynced(uuids: List<String>)

    @Query("UPDATE master_schedule_exceptions SET id = :serverId, timeStamp = :serverTimeStamp, isSynced = 1 WHERE uuid = :uuid")
    suspend fun updateServerSyncInfo(uuid: String, serverId: String, serverTimeStamp: Long)

    @Query("UPDATE master_schedule_exceptions SET isDeleted = 1, isSynced = 0, timeStamp = :updatedTimeStamp WHERE uuid = :uuid")
    suspend fun softDeleteByUuid(uuid: String, updatedTimeStamp: Long = System.currentTimeMillis())
}
