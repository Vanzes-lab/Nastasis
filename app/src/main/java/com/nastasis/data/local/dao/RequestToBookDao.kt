package com.nastasis.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nastasis.data.local.entity.RequestToBookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestToBookDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(request: RequestToBookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateAll(requests: List<RequestToBookEntity>)

    @Query("SELECT * FROM requests_to_book WHERE isDeleted = 0")
    fun getAllActive(): Flow<List<RequestToBookEntity>>

    @Query("SELECT * FROM requests_to_book WHERE masterUuid = :masterUuid AND isDeleted = 0 ORDER BY date DESC, time DESC")
    fun getActiveByMasterUuid(masterUuid: String): Flow<List<RequestToBookEntity>>

    @Query("SELECT * FROM requests_to_book WHERE masterUuid = :masterUuid AND direction = 'cTOm' AND parentRequestUuid IS NULL AND isDeleted = 0 ORDER BY date DESC, time DESC")
    fun getRootRequestsForMaster(masterUuid: String): Flow<List<RequestToBookEntity>>

    @Query("SELECT * FROM requests_to_book WHERE clientUuid = :clientUuid AND direction = 'cTOm' AND parentRequestUuid IS NULL AND isDeleted = 0 ORDER BY date DESC, time DESC")
    fun getRootRequestsForClient(clientUuid: String): Flow<List<RequestToBookEntity>>

    @Query("SELECT * FROM requests_to_book WHERE (uuid = :requestUuid OR parentRequestUuid = :requestUuid) AND isDeleted = 0 ORDER BY timeStamp ASC")
    fun getChatThread(requestUuid: String): Flow<List<RequestToBookEntity>>

    @Query("SELECT * FROM requests_to_book WHERE clientUuid = :clientUuid AND isDeleted = 0 ORDER BY date DESC, time DESC")
    fun getActiveByClientId(clientUuid: String): Flow<List<RequestToBookEntity>>

    @Query("SELECT * FROM requests_to_book WHERE uuid = :uuid AND isDeleted = 0")
    suspend fun getByUuid(uuid: String): RequestToBookEntity?

    @Query("SELECT * FROM requests_to_book WHERE id = :id AND isDeleted = 0")
    suspend fun getByServerId(id: String): RequestToBookEntity?

    @Query("SELECT * FROM requests_to_book WHERE timeStamp > :timeStamp")
    suspend fun getUpdatedSince(timeStamp: Long): List<RequestToBookEntity>

    @Query("SELECT MAX(timeStamp) FROM requests_to_book WHERE isSynced = 1")
    suspend fun getMaxTimeStamp(): Long?

    @Query("SELECT * FROM requests_to_book WHERE isSynced = 0")
    suspend fun getUnsynced(): List<RequestToBookEntity>

    @Query("UPDATE requests_to_book SET status = :status, rejectReason = :rejectReason, isSynced = 0, timeStamp = :timeStamp WHERE uuid = :uuid")
    suspend fun updateStatus(uuid: String, status: String, rejectReason: String?, timeStamp: Long = System.currentTimeMillis())

    @Query("UPDATE requests_to_book SET isSynced = 1 WHERE uuid IN (:uuids)")
    suspend fun markAsSynced(uuids: List<String>)

    @Query("UPDATE requests_to_book SET id = :serverId, timeStamp = :serverTimeStamp, isSynced = 1 WHERE uuid = :uuid")
    suspend fun updateServerSyncInfo(uuid: String, serverId: String, serverTimeStamp: Long)

    @Query("UPDATE requests_to_book SET isDeleted = 1, isSynced = 0, timeStamp = :updatedTimeStamp WHERE uuid = :uuid")
    suspend fun softDeleteByUuid(uuid: String, updatedTimeStamp: Long = System.currentTimeMillis())
}
