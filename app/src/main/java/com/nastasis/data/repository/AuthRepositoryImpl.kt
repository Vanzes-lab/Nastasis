package com.nastasis.data.repository

import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.dao.MasterDao
import com.nastasis.data.local.entity.ClientEntity
import com.nastasis.data.local.entity.MasterEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val masterDao: MasterDao,
    private val clientDao: ClientDao
) : AuthRepository {

    override suspend fun authenticateMasterOAuth(
        email: String,
        firstName: String,
        lastName: String,
        phone: String,
        description: String
    ): MasterEntity {
        val existingMaster = masterDao.getByEmail(email)
        if (existingMaster != null) {
            return existingMaster
        }

        val newMaster = MasterEntity(
            email = email,
            firstName = firstName,
            lastName = lastName,
            phone = phone,
            description = description,
            password = null,
            status = "Active",
            timeStamp = System.currentTimeMillis(),
            isSynced = false
        )
        masterDao.insertOrUpdate(newMaster)
        return newMaster
    }

    override suspend fun authenticateClientOAuth(email: String): ClientEntity? {
        return clientDao.getByEmail(email)
    }

    override suspend fun getMasterByEmail(email: String): MasterEntity? = masterDao.getByEmail(email)
    override suspend fun getClientByEmail(email: String): ClientEntity? = clientDao.getByEmail(email)
    override suspend fun getMasterByUuid(uuid: String): MasterEntity? = masterDao.getByUuid(uuid)
    override suspend fun getClientByUuid(uuid: String): ClientEntity? = clientDao.getByUuid(uuid)

    override suspend fun registerOrUpdateMaster(master: MasterEntity) {
        masterDao.insertOrUpdate(master.copy(
            timeStamp = System.currentTimeMillis(),
            isSynced = false
        ))
    }

    override suspend fun registerOrUpdateClient(client: ClientEntity) {
        clientDao.insertOrUpdate(client.copy(
            timeStamp = System.currentTimeMillis(),
            isSynced = false
        ))
    }

    override suspend fun getChangedMastersSince(timeStamp: Long): List<MasterEntity> = masterDao.getUpdatedSince(timeStamp)
    override suspend fun getChangedClientsSince(timeStamp: Long): List<ClientEntity> = clientDao.getUpdatedSince(timeStamp)

    override suspend fun getUnsyncedMasters(): List<MasterEntity> = masterDao.getUnsynced()
    override suspend fun getUnsyncedClients(): List<ClientEntity> = clientDao.getUnsynced()

    override suspend fun markMastersAsSynced(uuids: List<String>) {
        if (uuids.isNotEmpty()) masterDao.markAsSynced(uuids)
    }

    override suspend fun markClientsAsSynced(uuids: List<String>) {
        if (uuids.isNotEmpty()) clientDao.markAsSynced(uuids)
    }

    override suspend fun syncMastersWithServer(serverMasters: List<MasterEntity>) {
        val syncedMasters = serverMasters.map { it.copy(isSynced = true) }
        masterDao.insertOrUpdateAll(syncedMasters)
    }

    override suspend fun syncClientsWithServer(serverClients: List<ClientEntity>) {
        val syncedClients = serverClients.map { it.copy(isSynced = true) }
        clientDao.insertOrUpdateAll(syncedClients)
    }
}
