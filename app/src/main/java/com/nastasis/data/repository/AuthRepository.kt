package com.nastasis.data.repository

import com.nastasis.data.local.entity.ClientEntity
import com.nastasis.data.local.entity.MasterEntity

interface AuthRepository {
    suspend fun authenticateMasterOAuth(
        email: String,
        firstName: String,
        lastName: String,
        phone: String = "",
        description: String = ""
    ): MasterEntity

    suspend fun authenticateClientOAuth(email: String): ClientEntity?

    suspend fun getMasterByEmail(email: String): MasterEntity?
    suspend fun getClientByEmail(email: String): ClientEntity?
    suspend fun getMasterByUuid(uuid: String): MasterEntity?
    suspend fun getClientByUuid(uuid: String): ClientEntity?
    suspend fun registerOrUpdateMaster(master: MasterEntity)
    suspend fun registerOrUpdateClient(client: ClientEntity)
    suspend fun getChangedMastersSince(timeStamp: Long): List<MasterEntity>
    suspend fun getChangedClientsSince(timeStamp: Long): List<ClientEntity>
    suspend fun getUnsyncedMasters(): List<MasterEntity>
    suspend fun getUnsyncedClients(): List<ClientEntity>
    suspend fun markMastersAsSynced(uuids: List<String>)
    suspend fun markClientsAsSynced(uuids: List<String>)
    suspend fun syncMastersWithServer(serverMasters: List<MasterEntity>)
    suspend fun syncClientsWithServer(serverClients: List<ClientEntity>)
}
