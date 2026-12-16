package com.nastasis.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nastasis.data.local.entity.ProcedureEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProcedureDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(procedure: ProcedureEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAll(procedures: List<ProcedureEntity>)

    @Query("SELECT * FROM procedures WHERE isDeleted = 0")
    fun getAllActive(): Flow<List<ProcedureEntity>>

    @Query("SELECT * FROM procedures WHERE masterUuid = :masterUuid AND isDeleted = 0 ORDER BY name")
    fun getActiveByMasterUuid(masterUuid: String): Flow<List<ProcedureEntity>>

    @Query("SELECT * FROM procedures WHERE uuid = :uuid AND isDeleted = 0")
    suspend fun getByUuid(uuid: String): ProcedureEntity?

    @Query("SELECT * FROM procedures WHERE id = :id AND isDeleted = 0")
    suspend fun getByServerId(id: String): ProcedureEntity?

    @Query("SELECT * FROM procedures WHERE timeStamp > :timeStamp")
    suspend fun getUpdatedSince(timeStamp: Long): List<ProcedureEntity>

    @Query("SELECT MAX(timeStamp) FROM procedures WHERE isSynced = 1")
    suspend fun getMaxTimeStamp(): Long?

    @Query("SELECT * FROM procedures WHERE isSynced = 0")
    suspend fun getUnsynced(): List<ProcedureEntity>

    @Query("UPDATE procedures SET isSynced = 1 WHERE uuid IN (:uuids)")
    suspend fun markAsSynced(uuids: List<String>)

    @Query("UPDATE procedures SET id = :serverId, timeStamp = :serverTimeStamp, isSynced = 1 WHERE uuid = :uuid")
    suspend fun updateServerSyncInfo(uuid: String, serverId: String, serverTimeStamp: Long)

    @Query("UPDATE procedures SET isDeleted = 1, isSynced = 0, timeStamp = :updatedTimeStamp WHERE uuid = :uuid")
    suspend fun softDeleteByUuid(uuid: String, updatedTimeStamp: Long = System.currentTimeMillis())
}
