package com.nastasis.data.repository

import com.nastasis.data.local.dao.ClientDao
import com.nastasis.data.local.dao.MasterDao
import com.nastasis.data.local.entity.ClientEntity
import com.nastasis.data.local.entity.MasterEntity
import com.nastasis.data.remote.PocketBaseApi
import com.nastasis.data.remote.dto.CreateUserRequest
import com.nastasis.data.remote.dto.MasterDto
import com.nastasis.data.remote.dto.ClientDto
import com.nastasis.data.remote.dto.PasswordAuthRequest
import com.nastasis.data.remote.mapper.parseIsoToEpochMs
import com.nastasis.data.remote.mapper.toEntity
import com.nastasis.data.remote.token.TokenManager
import com.nastasis.data.sync.SyncTrigger
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val masterDao: MasterDao,
    private val clientDao: ClientDao,
    private val api: PocketBaseApi,
    private val tokenManager: TokenManager,
    private val syncTrigger: SyncTrigger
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

        val authResponse = try {
            api.authWithPassword(PasswordAuthRequest(email, password))
        } catch (e: HttpException) {
            if (e.code() == 400) {
                throw InvalidCredentialsException()
            }
            throw e
        }
        tokenManager.saveToken(authResponse.token)

        val now = System.currentTimeMillis()
        val masterDto = MasterDto(
            uuid = userRecord.id,
            email = email,
            firstName = firstName.ifBlank { "Мастер" },
            lastName = lastName,
            phone = phone,
            description = "",
            status = "Not Verified",
            isDeleted = false,
            updated = ""
        )

        val serverMasterDto = try {
            api.createMaster(masterDto)
        } catch (e: Exception) {
            null
        }

        val serverTimeStamp = serverMasterDto?.updated?.let { parseIsoToEpochMs(it) } ?: now
        val master = MasterEntity(
            uuid = userRecord.id,
            id = serverMasterDto?.id,
            email = email,
            firstName = firstName.ifBlank { "Мастер" },
            lastName = lastName,
            phone = phone,
            description = "",
            password = null,
            status = "Not Verified",
            timeStamp = serverTimeStamp,
            isSynced = (serverMasterDto != null)
        )
        masterDao.insertOrUpdate(master)
        syncTrigger.requestSync()
        master
    }

    override suspend fun loginMaster(
        email: String,
        password: String
    ): Result<MasterEntity> = runCatching {
        val authResponse = try {
            api.authWithPassword(PasswordAuthRequest(email, password))
        } catch (e: HttpException) {
            if (e.code() == 400) {
                throw InvalidCredentialsException()
            }
            throw e
        }
        tokenManager.saveToken(authResponse.token)
        val record = authResponse.record

        val serverResponse = try {
            api.getMasterByUuid("uuid='${record.id}'")
        } catch (e: Exception) {
            null
        }

        if (serverResponse == null || serverResponse.items.isEmpty()) {
            throw MasterNotAuthorizedException()
        }

        val serverMasterDto = serverResponse.items.first()
        if (serverMasterDto.status == "Blocked") {
            throw MasterBlockedException()
        }

        val serverTimeStamp = parseIsoToEpochMs(serverMasterDto.updated)
        val masterEntity = serverMasterDto.toEntity().copy(
            id = serverMasterDto.id,
            uuid = serverMasterDto.uuid,
            timeStamp = serverTimeStamp,
            isSynced = true
        )
        masterDao.insertOrUpdate(masterEntity)
        syncTrigger.requestSync()
        masterEntity
    }

    override suspend fun loginClient(
        email: String,
        password: String
    ): Result<ClientEntity?> = runCatching {
        val authResponse = try {
            api.authWithPassword(PasswordAuthRequest(email, password))
        } catch (e: HttpException) {
            if (e.code() == 400) {
                throw InvalidCredentialsException()
            }
            throw e
        }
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
            syncTrigger.requestSync()
            clientEntity
        } else {
            val localClient = clientDao.getByEmail(recordEmail) ?: clientDao.getByUuid(record.id)
            if (localClient != null) {
                syncTrigger.requestSync()
            }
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
        syncTrigger.requestSync()
        userRecord.id
    }

    override suspend fun getMasterByEmail(email: String): MasterEntity? = masterDao.getByEmail(email)
    override suspend fun getClientByEmail(email: String): ClientEntity? = clientDao.getByEmail(email)
    override suspend fun getMasterByUuid(uuid: String): MasterEntity? = masterDao.getByUuid(uuid)
    override suspend fun getClientByUuid(uuid: String): ClientEntity? = clientDao.getByUuid(uuid)

    override suspend fun registerOrUpdateMaster(master: MasterEntity) {
        masterDao.insertOrUpdate(master.copy(timeStamp = System.currentTimeMillis()))
        syncTrigger.requestSync()
    }

    override suspend fun registerOrUpdateClient(client: ClientEntity) {
        clientDao.insertOrUpdate(client.copy(timeStamp = System.currentTimeMillis()))
        syncTrigger.requestSync()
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
