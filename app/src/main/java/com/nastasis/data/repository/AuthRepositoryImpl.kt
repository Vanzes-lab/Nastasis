package com.nastasis.data.repository

import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.dao.MasterDao
import com.nastasis.data.local.entity.ClientEntity
import com.nastasis.data.local.entity.MasterEntity
import com.nastasis.data.remote.PocketBaseApi
import com.nastasis.data.remote.dto.CreateUserRequest
import com.nastasis.data.remote.dto.PasswordAuthRequest
import com.nastasis.data.remote.mapper.toEntity
import com.nastasis.data.remote.token.TokenManager
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val masterDao: MasterDao,
    private val clientDao: ClientDao,
    private val api: PocketBaseApi,
    private val tokenManager: TokenManager
) : AuthRepository {

    override suspend fun registerMaster(
        email: String,
        password: String,
        firstName: String,
        lastName: String,
        phone: String
    ): Result<MasterEntity> = runCatching {
        val createUserRequest = CreateUserRequest(
            email = email,
            password = password,
            passwordConfirm = password,
            name = "$firstName $lastName".trim(),
            emailVisibility = true
        )

        val userRecord = try {
            api.createUser(createUserRequest)
        } catch (e: HttpException) {
            val errorBody = e.response()?.errorBody()?.string()
            if (e.code() == 400 && (errorBody?.contains("validation_not_unique") == true || errorBody?.contains("email") == true)) {
                throw EmailAlreadyRegisteredException()
            }
            throw e
        }

        val authResponse = api.authWithPassword(PasswordAuthRequest(email, password))
        tokenManager.saveToken(authResponse.token)

        val master = MasterEntity(
            uuid = userRecord.id,
            id = null,
            email = email,
            firstName = firstName.ifBlank { "Мастер" },
            lastName = lastName,
            phone = phone,
            description = "",
            password = null,
            status = "Not Verified",
            timeStamp = System.currentTimeMillis(),
            isSynced = false
        )
        masterDao.insertOrUpdate(master)
        master
    }

    override suspend fun loginMaster(
        email: String,
        password: String
    ): Result<MasterEntity> = runCatching {
        val authResponse = api.authWithPassword(PasswordAuthRequest(email, password))
        tokenManager.saveToken(authResponse.token)
        val record = authResponse.record

        val serverResponse = try {
            api.getMasterByUuid("uuid='${record.id}'")
        } catch (e: Exception) {
            null
        }

        val serverMasterDto = serverResponse?.items?.firstOrNull()

        val master = if (serverMasterDto != null) {
            val masterEntity = serverMasterDto.toEntity().copy(
                id = serverMasterDto.id,
                uuid = serverMasterDto.uuid,
                isSynced = true
            )
            masterDao.insertOrUpdate(masterEntity)
            masterEntity
        } else {
            val recordEmail = record.email ?: email
            var localMaster = masterDao.getByUuid(record.id) ?: masterDao.getByEmail(recordEmail)
            if (localMaster == null) {
                localMaster = MasterEntity(
                    uuid = record.id,
                    id = null,
                    email = recordEmail,
                    firstName = record.name.ifBlank { "Мастер" },
                    lastName = "",
                    phone = "",
                    description = "",
                    password = null,
                    status = "Active",
                    timeStamp = System.currentTimeMillis(),
                    isSynced = false
                )
                masterDao.insertOrUpdate(localMaster)
            }
            localMaster
        }
        master
    }

    override suspend fun loginClient(
        email: String,
        password: String
    ): Result<ClientEntity?> = runCatching {
        val authResponse = api.authWithPassword(PasswordAuthRequest(email, password))
        tokenManager.saveToken(authResponse.token)
        val record = authResponse.record
        val recordEmail = record.email ?: email

        val serverResponse = try {
            api.getClientByEmailOrUuid("uuid='${record.id}' || email='$recordEmail'")
        } catch (e: Exception) {
            null
        }

        val serverClientDto = serverResponse?.items?.firstOrNull()

        if (serverClientDto != null) {
            val masterUuid = serverClientDto.masterUuid

            if (masterUuid.isNotBlank() && masterDao.getByUuid(masterUuid) == null) {
                val masterServerResponse = try {
                    api.getMasterByUuid("uuid='$masterUuid'")
                } catch (e: Exception) {
                    null
                }
                val masterDto = masterServerResponse?.items?.firstOrNull()
                if (masterDto != null) {
                    val masterEntity = masterDto.toEntity().copy(
                        id = masterDto.id,
                        uuid = masterDto.uuid,
                        isSynced = true
                    )
                    masterDao.insertOrUpdate(masterEntity)
                }
            }

            val clientEntity = serverClientDto.toEntity().copy(
                id = serverClientDto.id,
                uuid = serverClientDto.uuid,
                masterUuid = masterUuid,
                isSynced = true
            )
            clientDao.insertOrUpdate(clientEntity)
            clientEntity
        } else {
            val localClient = clientDao.getByEmail(recordEmail) ?: clientDao.getByUuid(record.id)
            localClient
        }
    }

    override suspend fun createClientUser(
        email: String,
        password: String
    ): Result<String> = runCatching {
        val userRecord = try {
            api.createUser(
                CreateUserRequest(
                    email = email,
                    password = password,
                    passwordConfirm = password,
                    emailVisibility = true
                )
            )
        } catch (e: HttpException) {
            val errorBody = e.response()?.errorBody()?.string()
            if (e.code() == 400 && (errorBody?.contains("validation_not_unique") == true || errorBody?.contains("email") == true)) {
                throw EmailAlreadyRegisteredException()
            }
            throw e
        }
        userRecord.id
    }

    override suspend fun getMasterByEmail(email: String): MasterEntity? = masterDao.getByEmail(email)
    override suspend fun getClientByEmail(email: String): ClientEntity? = clientDao.getByEmail(email)
    override suspend fun getMasterByUuid(uuid: String): MasterEntity? = masterDao.getByUuid(uuid)
    override suspend fun getClientByUuid(uuid: String): ClientEntity? = clientDao.getByUuid(uuid)

    override suspend fun registerOrUpdateMaster(master: MasterEntity) {
        masterDao.insertOrUpdate(master.copy(timeStamp = System.currentTimeMillis()))
    }

    override suspend fun registerOrUpdateClient(client: ClientEntity) {
        clientDao.insertOrUpdate(client.copy(timeStamp = System.currentTimeMillis()))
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
