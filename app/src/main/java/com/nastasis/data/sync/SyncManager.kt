package com.nastasis.data.sync

import android.util.Log
import androidx.room.withTransaction
import com.nastasis.data.local.AppDatabase
import com.nastasis.data.local.dao.*
import com.nastasis.data.remote.PocketBaseApi
import com.nastasis.data.remote.mapper.*
import retrofit2.HttpException
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncManager @Inject constructor(
    private val db: AppDatabase,
    private val api: PocketBaseApi,
    private val masterDao: MasterDao,
    private val clientDao: ClientDao,
    private val procedureDao: ProcedureDao,
    private val masterScheduleDao: MasterScheduleDao,
    private val masterScheduleExceptionDao: MasterScheduleExceptionDao,
    private val scheduleDao: ScheduleDao,
    private val requestToBookDao: RequestToBookDao,
    private val sessionManager: UserSessionManager
) {

    suspend fun performSync() {
        pushLocalChanges()
        pullServerChanges()
    }

    // ==========================================
    // 1. PUSH: Отправка локальных изменений
    // ==========================================

    private suspend fun pushLocalChanges() {
        pushMasters()
        pushClients()
        pushProcedures()
        pushMasterSchedules()
        pushMasterScheduleExceptions()
        pushSchedules()
        pushRequestsToBook()
    }

    private suspend fun pushMasters() {
        val unsynced = masterDao.getUnsynced()
        for (item in unsynced) {
            try {
                val dto = item.toDto()
                val responseDto = if (item.id.isNullOrBlank()) {
                    api.createMaster(dto.copy(id = null))
                } else {
                    try {
                        api.updateMaster(item.id, dto)
                    } catch (e: HttpException) {
                        if (e.code() == 404) {
                            api.createMaster(dto.copy(id = null))
                        } else {
                            throw e
                        }
                    }
                }
                val serverTimeStamp = parseIsoToEpochMs(responseDto.updated)
                responseDto.id?.let { serverId ->
                    masterDao.updateServerSyncInfo(item.uuid, serverId, serverTimeStamp)
                }
            } catch (e: HttpException) {
                Log.e("SYNC_PUSH", "pushMasters error code=${e.code()} body=${e.response()?.errorBody()?.string()}", e)
            } catch (e: Exception) {
                Log.e("SYNC_PUSH", "pushMasters exception=${e.message}", e)
            }
        }
    }

    private suspend fun pushClients() {
        val unsynced = clientDao.getUnsynced()
        for (item in unsynced) {
            try {
                val dto = item.toDto()
                val responseDto = if (item.id.isNullOrBlank()) {
                    api.createClient(dto.copy(id = null))
                } else {
                    try {
                        api.updateClient(item.id, dto)
                    } catch (e: HttpException) {
                        if (e.code() == 404) {
                            api.createClient(dto.copy(id = null))
                        } else {
                            throw e
                        }
                    }
                }
                val serverTimeStamp = parseIsoToEpochMs(responseDto.updated)
                responseDto.id?.let { serverId ->
                    clientDao.updateServerSyncInfo(item.uuid, serverId, serverTimeStamp)
                }
            } catch (e: HttpException) {
                Log.e("SYNC_PUSH", "pushClients error code=${e.code()} body=${e.response()?.errorBody()?.string()}", e)
            } catch (e: Exception) {
                Log.e("SYNC_PUSH", "pushClients exception=${e.message}", e)
            }
        }
    }

    private suspend fun pushProcedures() {
        val unsynced = procedureDao.getUnsynced()
        for (item in unsynced) {
            try {
                val dto = item.toDto()
                val responseDto = if (item.id.isNullOrBlank()) {
                    api.createProcedure(dto.copy(id = null))
                } else {
                    try {
                        api.updateProcedure(item.id, dto)
                    } catch (e: HttpException) {
                        if (e.code() == 404) {
                            api.createProcedure(dto.copy(id = null))
                        } else {
                            throw e
                        }
                    }
                }
                val serverTimeStamp = parseIsoToEpochMs(responseDto.updated)
                responseDto.id?.let { serverId ->
                    procedureDao.updateServerSyncInfo(item.uuid, serverId, serverTimeStamp)
                }
            } catch (e: HttpException) {
                Log.e("SYNC_PUSH", "pushProcedures error code=${e.code()} body=${e.response()?.errorBody()?.string()}", e)
            } catch (e: Exception) {
                Log.e("SYNC_PUSH", "pushProcedures exception=${e.message}", e)
            }
        }
    }

    private suspend fun pushMasterSchedules() {
        val unsynced = masterScheduleDao.getUnsynced()
        for (item in unsynced) {
            try {
                val dto = item.toDto()
                val responseDto = if (item.id.isNullOrBlank()) {
                    api.createMasterSchedule(dto.copy(id = null))
                } else {
                    try {
                        api.updateMasterSchedule(item.id, dto)
                    } catch (e: HttpException) {
                        if (e.code() == 404) {
                            api.createMasterSchedule(dto.copy(id = null))
                        } else {
                            throw e
                        }
                    }
                }
                val serverTimeStamp = parseIsoToEpochMs(responseDto.updated)
                responseDto.id?.let { serverId ->
                    masterScheduleDao.updateServerSyncInfo(item.uuid, serverId, serverTimeStamp)
                }
            } catch (e: HttpException) {
                Log.e("SYNC_PUSH", "pushMasterSchedules error code=${e.code()} body=${e.response()?.errorBody()?.string()}", e)
            } catch (e: Exception) {
                Log.e("SYNC_PUSH", "pushMasterSchedules exception=${e.message}", e)
            }
        }
    }

    private suspend fun pushMasterScheduleExceptions() {
        val unsynced = masterScheduleExceptionDao.getUnsynced()
        for (item in unsynced) {
            try {
                val dto = item.toDto()
                val responseDto = if (item.id.isNullOrBlank()) {
                    api.createMasterScheduleException(dto.copy(id = null))
                } else {
                    try {
                        api.updateMasterScheduleException(item.id, dto)
                    } catch (e: HttpException) {
                        if (e.code() == 404) {
                            api.createMasterScheduleException(dto.copy(id = null))
                        } else {
                            throw e
                        }
                    }
                }
                val serverTimeStamp = parseIsoToEpochMs(responseDto.updated)
                responseDto.id?.let { serverId ->
                    masterScheduleExceptionDao.updateServerSyncInfo(item.uuid, serverId, serverTimeStamp)
                }
            } catch (e: HttpException) {
                Log.e("SYNC_PUSH", "pushMasterScheduleExceptions error code=${e.code()} body=${e.response()?.errorBody()?.string()}", e)
            } catch (e: Exception) {
                Log.e("SYNC_PUSH", "pushMasterScheduleExceptions exception=${e.message}", e)
            }
        }
    }

    private suspend fun pushSchedules() {
        val unsynced = scheduleDao.getUnsynced()
        for (item in unsynced) {
            try {
                val dto = item.toDto()
                val responseDto = if (item.id.isNullOrBlank()) {
                    api.createSchedule(dto.copy(id = null))
                } else {
                    try {
                        api.updateSchedule(item.id, dto)
                    } catch (e: HttpException) {
                        if (e.code() == 404) {
                            api.createSchedule(dto.copy(id = null))
                        } else {
                            throw e
                        }
                    }
                }
                val serverTimeStamp = parseIsoToEpochMs(responseDto.updated)
                responseDto.id?.let { serverId ->
                    scheduleDao.updateServerSyncInfo(item.uuid, serverId, serverTimeStamp)
                }
            } catch (e: HttpException) {
                Log.e("SYNC_PUSH", "pushSchedules error code=${e.code()} body=${e.response()?.errorBody()?.string()}", e)
            } catch (e: Exception) {
                Log.e("SYNC_PUSH", "pushSchedules exception=${e.message}", e)
            }
        }
    }

    private suspend fun pushRequestsToBook() {
        val unsynced = requestToBookDao.getUnsynced()
        for (item in unsynced) {
            try {
                val dto = item.toDto()
                val responseDto = if (item.id.isNullOrBlank()) {
                    api.createRequestToBook(dto.copy(id = null))
                } else {
                    try {
                        api.updateRequestToBook(item.id, dto)
                    } catch (e: HttpException) {
                        if (e.code() == 404) {
                            api.createRequestToBook(dto.copy(id = null))
                        } else {
                            throw e
                        }
                    }
                }
                val serverTimeStamp = parseIsoToEpochMs(responseDto.updated)
                responseDto.id?.let { serverId ->
                    requestToBookDao.updateServerSyncInfo(item.uuid, serverId, serverTimeStamp)
                }
            } catch (e: HttpException) {
                Log.e("SYNC_PUSH", "pushRequestsToBook error code=${e.code()} body=${e.response()?.errorBody()?.string()}", e)
            } catch (e: Exception) {
                Log.e("SYNC_PUSH", "pushRequestsToBook exception=${e.message}", e)
            }
        }
    }

    // ==========================================
    // 2. PULL: Загрузка изменений с сервера
    // ==========================================

    private suspend fun pullServerChanges() {
        val session = sessionManager.getCurrentSession() ?: return

        pullMasters(session)
        pullClients(session)
        pullProcedures(session)
        pullMasterSchedules(session)
        pullMasterScheduleExceptions(session)
        pullSchedules(session)
        pullRequestsToBook(session)
    }

    private fun formatFilterTime(epochMs: Long): String {
        val instant = Instant.ofEpochMilli(epochMs)
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)
        return formatter.format(instant)
    }

    private suspend fun pullMasters(session: UserSession) {
        val maxLocalTimeStamp = masterDao.getMaxTimeStamp() ?: 0L
        val formattedTime = formatFilterTime(maxLocalTimeStamp)

        val roleFilter = when (session.userRole) {
            UserRole.MASTER -> "uuid = '${session.userUuid}'"
            UserRole.CLIENT -> if (!session.masterUuid.isNullOrBlank()) "uuid = '${session.masterUuid}'" else null
        } ?: return

        val filter = "$roleFilter && updated > '$formattedTime'"

        var page = 1
        while (true) {
            val response = api.getMasters(page = page, perPage = 100, filter = filter)
            if (response.items.isEmpty()) break

            db.withTransaction {
                for (dto in response.items) {
                    val serverTimeStamp = parseIsoToEpochMs(dto.updated)
                    val local = masterDao.getByUuid(dto.uuid)
                    if (local == null || serverTimeStamp > local.timeStamp) {
                        val entityToSave = dto.toEntity().copy(
                            id = dto.id,
                            uuid = dto.uuid,
                            timeStamp = serverTimeStamp,
                            isSynced = true
                        )
                        masterDao.insertOrUpdate(entityToSave)
                    }
                }
            }

            if (page >= response.totalPages) break
            page++
        }
    }

    private suspend fun pullClients(session: UserSession) {
        val maxLocalTimeStamp = clientDao.getMaxTimeStamp() ?: 0L
        val formattedTime = formatFilterTime(maxLocalTimeStamp)

        val filter = when (session.userRole) {
            UserRole.MASTER -> "masterUuid = '${session.userUuid}' && updated > '$formattedTime'"
            UserRole.CLIENT -> "uuid = '${session.userUuid}' && updated > '$formattedTime'"
        }

        var page = 1
        while (true) {
            val response = api.getClients(page = page, perPage = 100, filter = filter)
            if (response.items.isEmpty()) break

            db.withTransaction {
                for (dto in response.items) {
                    val serverTimeStamp = parseIsoToEpochMs(dto.updated)
                    val local = clientDao.getByUuid(dto.uuid)
                    if (local == null || serverTimeStamp > local.timeStamp) {
                        val entityToSave = dto.toEntity().copy(
                            id = dto.id,
                            uuid = dto.uuid,
                            masterUuid = dto.masterUuid,
                            timeStamp = serverTimeStamp,
                            isSynced = true
                        )
                        clientDao.insertOrUpdate(entityToSave)
                    }
                }
            }

            if (page >= response.totalPages) break
            page++
        }
    }

    private suspend fun pullProcedures(session: UserSession) {
        val targetMasterUuid = when (session.userRole) {
            UserRole.MASTER -> session.userUuid
            UserRole.CLIENT -> session.masterUuid
        } ?: return

        val maxLocalTimeStamp = procedureDao.getMaxTimeStamp() ?: 0L
        val formattedTime = formatFilterTime(maxLocalTimeStamp)
        val filter = "masterUuid = '$targetMasterUuid' && updated > '$formattedTime'"

        var page = 1
        while (true) {
            val response = api.getProcedures(page = page, perPage = 100, filter = filter)
            if (response.items.isEmpty()) break

            db.withTransaction {
                for (dto in response.items) {
                    val serverTimeStamp = parseIsoToEpochMs(dto.updated)
                    val local = procedureDao.getByUuid(dto.uuid)
                    if (local == null || serverTimeStamp > local.timeStamp) {
                        val entityToSave = dto.toEntity().copy(
                            id = dto.id,
                            uuid = dto.uuid,
                            masterUuid = dto.masterUuid,
                            timeStamp = serverTimeStamp,
                            isSynced = true
                        )
                        procedureDao.insertOrUpdate(entityToSave)
                    }
                }
            }

            if (page >= response.totalPages) break
            page++
        }
    }

    private suspend fun pullMasterSchedules(session: UserSession) {
        val targetMasterUuid = when (session.userRole) {
            UserRole.MASTER -> session.userUuid
            UserRole.CLIENT -> session.masterUuid
        } ?: return

        val maxLocalTimeStamp = masterScheduleDao.getMaxTimeStamp() ?: 0L
        val formattedTime = formatFilterTime(maxLocalTimeStamp)
        val filter = "masterUuid = '$targetMasterUuid' && updated > '$formattedTime'"

        var page = 1
        while (true) {
            val response = api.getMasterSchedules(page = page, perPage = 100, filter = filter)
            if (response.items.isEmpty()) break

            db.withTransaction {
                for (dto in response.items) {
                    val serverTimeStamp = parseIsoToEpochMs(dto.updated)
                    val local = masterScheduleDao.getByUuid(dto.uuid)
                    if (local == null || serverTimeStamp > local.timeStamp) {
                        val entityToSave = dto.toEntity().copy(
                            id = dto.id,
                            uuid = dto.uuid,
                            masterUuid = dto.masterUuid,
                            timeStamp = serverTimeStamp,
                            isSynced = true
                        )
                        masterScheduleDao.insertOrUpdate(entityToSave)
                    }
                }
            }

            if (page >= response.totalPages) break
            page++
        }
    }

    private suspend fun pullMasterScheduleExceptions(session: UserSession) {
        val targetMasterUuid = when (session.userRole) {
            UserRole.MASTER -> session.userUuid
            UserRole.CLIENT -> session.masterUuid
        } ?: return

        val maxLocalTimeStamp = masterScheduleExceptionDao.getMaxTimeStamp() ?: 0L
        val formattedTime = formatFilterTime(maxLocalTimeStamp)
        val filter = "masterUuid = '$targetMasterUuid' && updated > '$formattedTime'"

        var page = 1
        while (true) {
            val response = api.getMasterScheduleExceptions(page = page, perPage = 100, filter = filter)
            if (response.items.isEmpty()) break

            db.withTransaction {
                for (dto in response.items) {
                    val serverTimeStamp = parseIsoToEpochMs(dto.updated)
                    val local = masterScheduleExceptionDao.getByUuid(dto.uuid)
                    if (local == null || serverTimeStamp > local.timeStamp) {
                        val entityToSave = dto.toEntity().copy(
                            id = dto.id,
                            uuid = dto.uuid,
                            masterUuid = dto.masterUuid,
                            timeStamp = serverTimeStamp,
                            isSynced = true
                        )
                        masterScheduleExceptionDao.insertOrUpdate(entityToSave)
                    }
                }
            }

            if (page >= response.totalPages) break
            page++
        }
    }

    private suspend fun pullSchedules(session: UserSession) {
        val roleFilter = when (session.userRole) {
            UserRole.MASTER -> "masterUuid = '${session.userUuid}'"
            UserRole.CLIENT -> "clientUuid = '${session.userUuid}'"
        }

        val maxLocalTimeStamp = scheduleDao.getMaxTimeStamp() ?: 0L
        val formattedTime = formatFilterTime(maxLocalTimeStamp)
        val filter = "$roleFilter && updated > '$formattedTime'"

        var page = 1
        while (true) {
            val response = api.getSchedules(page = page, perPage = 100, filter = filter)
            if (response.items.isEmpty()) break

            db.withTransaction {
                for (dto in response.items) {
                    // Защита от SQLite ForeignKey constraint violation
                    var hasClient = (clientDao.getByUuid(dto.clientUuid) != null)
                    if (!hasClient) {
                        val clientServerRes = try {
                            api.getClientByEmailOrUuid("uuid='${dto.clientUuid}'")
                        } catch (e: Exception) {
                            null
                        }
                        val clientDto = clientServerRes?.items?.firstOrNull()
                        if (clientDto != null) {
                            clientDao.insertOrUpdate(clientDto.toEntity().copy(id = clientDto.id, uuid = clientDto.uuid, isSynced = true))
                            hasClient = true
                        }
                    }

                    var hasMaster = (masterDao.getByUuid(dto.masterUuid) != null)
                    if (!hasMaster) {
                        val masterServerRes = try {
                            api.getMasterByUuid("uuid='${dto.masterUuid}'")
                        } catch (e: Exception) {
                            null
                        }
                        val masterDto = masterServerRes?.items?.firstOrNull()
                        if (masterDto != null) {
                            masterDao.insertOrUpdate(masterDto.toEntity().copy(id = masterDto.id, uuid = masterDto.uuid, isSynced = true))
                            hasMaster = true
                        }
                    }

                    if (!hasClient || !hasMaster) {
                        Log.w("SYNC_PULL", "Skip schedule ${dto.uuid}: client ${dto.clientUuid} or master ${dto.masterUuid} not found")
                        continue
                    }

                    val serverTimeStamp = parseIsoToEpochMs(dto.updated)
                    val local = scheduleDao.getByUuid(dto.uuid)
                    if (local == null || serverTimeStamp > local.timeStamp) {
                        val entityToSave = dto.toEntity().copy(
                            id = dto.id,
                            uuid = dto.uuid,
                            masterUuid = dto.masterUuid,
                            clientUuid = dto.clientUuid,
                            timeStamp = serverTimeStamp,
                            isSynced = true
                        )
                        scheduleDao.insertOrUpdate(entityToSave)
                    }
                }
            }

            if (page >= response.totalPages) break
            page++
        }
    }

    private suspend fun pullRequestsToBook(session: UserSession) {
        val roleFilter = when (session.userRole) {
            UserRole.MASTER -> "masterUuid = '${session.userUuid}'"
            UserRole.CLIENT -> "clientUuid = '${session.userUuid}'"
        }

        val maxLocalTimeStamp = requestToBookDao.getMaxTimeStamp() ?: 0L
        val formattedTime = formatFilterTime(maxLocalTimeStamp)
        val filter = "$roleFilter && updated > '$formattedTime'"

        var page = 1
        while (true) {
            val response = api.getRequestsToBook(page = page, perPage = 100, filter = filter)
            if (response.items.isEmpty()) break

            db.withTransaction {
                for (dto in response.items) {
                    val serverTimeStamp = parseIsoToEpochMs(dto.updated)
                    val local = requestToBookDao.getByUuid(dto.uuid)
                    if (local == null || serverTimeStamp > local.timeStamp) {
                        val entityToSave = dto.toEntity().copy(
                            id = dto.id,
                            uuid = dto.uuid,
                            masterUuid = dto.masterUuid,
                            clientUuid = dto.clientUuid,
                            timeStamp = serverTimeStamp,
                            isSynced = true
                        )
                        requestToBookDao.insertOrUpdate(entityToSave)
                    }
                }
            }

            if (page >= response.totalPages) break
            page++
        }
    }
}
