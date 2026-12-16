package com.nastasis.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nastasis.data.local.entity.MasterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MasterDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(master: MasterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAll(masters: List<MasterEntity>)

    @Query("SELECT * FROM masters WHERE isDeleted = 0")
    fun getAllActive(): Flow<List<MasterEntity>>

    @Query("SELECT * FROM masters WHERE uuid = :uuid AND isDeleted = 0")
    suspend fun getByUuid(uuid: String): MasterEntity?

    @Query("SELECT * FROM masters WHERE email = :email AND isDeleted = 0")
    suspend fun getByEmail(email: String): MasterEntity?

    @Query("SELECT * FROM masters WHERE id = :id AND isDeleted = 0")
    suspend fun getByServerId(id: String): MasterEntity?

    @Query("SELECT * FROM masters WHERE timeStamp > :timeStamp")
    suspend fun getUpdatedSince(timeStamp: Long): List<MasterEntity>

    @Query("SELECT MAX(timeStamp) FROM masters WHERE isSynced = 1")
    suspend fun getMaxTimeStamp(): Long?

    @Query("SELECT * FROM masters WHERE isSynced = 0")
    suspend fun getUnsynced(): List<MasterEntity>

    @Query("UPDATE masters SET isSynced = 1 WHERE uuid IN (:uuids)")
    suspend fun markAsSynced(uuids: List<String>)

    @Query("UPDATE masters SET id = :serverId, timeStamp = :serverTimeStamp, isSynced = 1 WHERE uuid = :uuid")
    suspend fun updateServerSyncInfo(uuid: String, serverId: String, serverTimeStamp: Long)

    @Query("UPDATE masters SET isDeleted = 1, isSynced = 0, timeStamp = :updatedTimeStamp WHERE uuid = :uuid")
    suspend fun softDeleteByUuid(uuid: String, updatedTimeStamp: Long = System.currentTimeMillis())
}
