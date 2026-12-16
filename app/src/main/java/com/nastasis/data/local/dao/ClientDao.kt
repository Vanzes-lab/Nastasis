package com.nastasis.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nastasis.data.local.entity.ClientEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ClientDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(client: ClientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAll(clients: List<ClientEntity>)

    @Query("SELECT * FROM clients WHERE isDeleted = 0")
    fun getAllActive(): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE masterUuid = :masterUuid AND isDeleted = 0 ORDER BY firstName, lastName")
    fun getActiveByMasterUuid(masterUuid: String): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE uuid = :uuid AND isDeleted = 0")
    suspend fun getByUuid(uuid: String): ClientEntity?

    @Query("SELECT * FROM clients WHERE email = :email AND isDeleted = 0")
    suspend fun getByEmail(email: String): ClientEntity?

    @Query("SELECT * FROM clients WHERE id = :id AND isDeleted = 0")
    suspend fun getByServerId(id: String): ClientEntity?

    @Query("SELECT * FROM clients WHERE timeStamp > :timeStamp")
    suspend fun getUpdatedSince(timeStamp: Long): List<ClientEntity>

    @Query("SELECT MAX(timeStamp) FROM clients WHERE isSynced = 1")
    suspend fun getMaxTimeStamp(): Long?

    @Query("SELECT * FROM clients WHERE isSynced = 0")
    suspend fun getUnsynced(): List<ClientEntity>

    @Query("UPDATE clients SET isSynced = 1 WHERE uuid IN (:uuids)")
    suspend fun markAsSynced(uuids: List<String>)

    @Query("UPDATE clients SET id = :serverId, timeStamp = :serverTimeStamp, isSynced = 1 WHERE uuid = :uuid")
    suspend fun updateServerSyncInfo(uuid: String, serverId: String, serverTimeStamp: Long)

    @Query("UPDATE clients SET isDeleted = 1, isSynced = 0, timeStamp = :updatedTimeStamp WHERE uuid = :uuid")
    suspend fun softDeleteByUuid(uuid: String, updatedTimeStamp: Long = System.currentTimeMillis())
}
