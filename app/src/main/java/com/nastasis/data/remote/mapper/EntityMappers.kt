package com.nastasis.data.remote.mapper

import com.nastasis.data.local.entity.*
import com.nastasis.data.remote.dto.*
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

fun parseIsoToEpochMs(isoString: String?): Long {
    if (isoString.isNullOrBlank()) return System.currentTimeMillis()
    return try {
        val formatted = isoString.replace(" ", "T")
        Instant.parse(formatted).toEpochMilli()
    } catch (e: Exception) {
        System.currentTimeMillis()
    }
}

fun formatEpochMsToIso(epochMs: Long): String {
    return Instant.ofEpochMilli(epochMs).toString().replace("T", " ")
}

// Master Mappers
fun MasterDto.toEntity(): MasterEntity = MasterEntity(
    uuid = uuid,
    id = id,
    timeStamp = parseIsoToEpochMs(updated),
    isDeleted = isDeleted,
    isSynced = true,
    email = email,
    firstName = firstName,
    lastName = lastName,
    phone = phone,
    description = description,
    password = password,
    status = status
)

fun MasterEntity.toDto(): MasterDto = MasterDto(
    id = id,
    uuid = uuid,
    updated = if (timeStamp > 0) formatEpochMsToIso(timeStamp) else null,
    isDeleted = isDeleted,
    email = email,
    firstName = firstName,
    lastName = lastName,
    phone = phone,
    description = description,
    password = password,
    status = status
)

// Client Mappers
fun ClientDto.toEntity(): ClientEntity = ClientEntity(
    uuid = uuid,
    id = id,
    timeStamp = parseIsoToEpochMs(updated),
    isDeleted = isDeleted,
    isSynced = true,
    email = email,
    firstName = firstName,
    lastName = lastName,
    phone = phone,
    password = password,
    masterUuid = masterUuid
)

fun ClientEntity.toDto(): ClientDto = ClientDto(
    id = id,
    uuid = uuid,
    updated = if (timeStamp > 0) formatEpochMsToIso(timeStamp) else null,
    isDeleted = isDeleted,
    email = email,
    firstName = firstName,
    lastName = lastName,
    phone = phone,
    password = password,
    masterUuid = masterUuid
)

// Procedure Mappers
fun ProcedureDto.toEntity(): ProcedureEntity = ProcedureEntity(
    uuid = uuid,
    id = id,
    timeStamp = parseIsoToEpochMs(updated),
    isDeleted = isDeleted,
    isSynced = true,
    masterUuid = masterUuid,
    name = name,
    description = description,
    price = price,
    duration = duration
)

fun ProcedureEntity.toDto(): ProcedureDto = ProcedureDto(
    id = id,
    uuid = uuid,
    updated = if (timeStamp > 0) formatEpochMsToIso(timeStamp) else null,
    isDeleted = isDeleted,
    masterUuid = masterUuid,
    name = name,
    description = description,
    price = price,
    duration = duration
)

// MasterSchedule Mappers
fun MasterScheduleDto.toEntity(): MasterScheduleEntity = MasterScheduleEntity(
    uuid = uuid,
    id = id,
    timeStamp = parseIsoToEpochMs(updated),
    isDeleted = isDeleted,
    isSynced = true,
    masterUuid = masterUuid,
    dayOfWeek = dayOfWeek,
    startTime = LocalTime.parse(startTime),
    endTime = LocalTime.parse(endTime),
    isDayOff = isDayOff
)

fun MasterScheduleEntity.toDto(): MasterScheduleDto = MasterScheduleDto(
    id = id,
    uuid = uuid,
    updated = if (timeStamp > 0) formatEpochMsToIso(timeStamp) else null,
    isDeleted = isDeleted,
    masterUuid = masterUuid,
    dayOfWeek = dayOfWeek,
    startTime = startTime.toString(),
    endTime = endTime.toString(),
    isDayOff = isDayOff
)

// MasterScheduleException Mappers
fun MasterScheduleExceptionDto.toEntity(): MasterScheduleExceptionEntity = MasterScheduleExceptionEntity(
    uuid = uuid,
    id = id,
    timeStamp = parseIsoToEpochMs(updated),
    isDeleted = isDeleted,
    isSynced = true,
    masterUuid = masterUuid,
    exceptionDate = LocalDate.parse(exceptionDate),
    isDayOff = isDayOff,
    startTime = startTime?.let { LocalTime.parse(it) },
    endTime = endTime?.let { LocalTime.parse(it) },
    reason = reason
)

fun MasterScheduleExceptionEntity.toDto(): MasterScheduleExceptionDto = MasterScheduleExceptionDto(
    id = id,
    uuid = uuid,
    updated = if (timeStamp > 0) formatEpochMsToIso(timeStamp) else null,
    isDeleted = isDeleted,
    masterUuid = masterUuid,
    exceptionDate = exceptionDate.toString(),
    isDayOff = isDayOff,
    startTime = startTime?.toString(),
    endTime = endTime?.toString(),
    reason = reason
)

// Schedule Mappers
fun ScheduleDto.toEntity(): ScheduleEntity = ScheduleEntity(
    uuid = uuid,
    id = id,
    timeStamp = parseIsoToEpochMs(updated),
    isDeleted = isDeleted,
    isSynced = true,
    masterUuid = masterUuid,
    clientUuid = clientUuid,
    procedureUuids = procedureUuids,
    date = LocalDate.parse(date),
    time = LocalTime.parse(time),
    duration = duration,
    status = status,
    clientCancelReason = clientCancelReason,
    masterCancelReason = masterCancelReason
)

fun ScheduleEntity.toDto(): ScheduleDto = ScheduleDto(
    id = id,
    uuid = uuid,
    updated = if (timeStamp > 0) formatEpochMsToIso(timeStamp) else null,
    isDeleted = isDeleted,
    masterUuid = masterUuid,
    clientUuid = clientUuid,
    procedureUuids = procedureUuids,
    date = date.toString(),
    time = time.toString(),
    duration = duration,
    status = status,
    clientCancelReason = clientCancelReason,
    masterCancelReason = masterCancelReason
)

// RequestToBook Mappers
fun RequestToBookDto.toEntity(): RequestToBookEntity = RequestToBookEntity(
    uuid = uuid,
    id = id,
    timeStamp = parseIsoToEpochMs(updated),
    isDeleted = isDeleted,
    isSynced = true,
    masterUuid = masterUuid,
    clientUuid = clientUuid,
    procedureUuids = procedureUuids,
    direction = direction,
    messageText = messageText,
    date = LocalDate.parse(date),
    time = LocalTime.parse(time),
    status = status,
    parentRequestUuid = parentRequestUuid,
    rejectReason = rejectReason
)

fun RequestToBookEntity.toDto(): RequestToBookDto = RequestToBookDto(
    id = id,
    uuid = uuid,
    updated = if (timeStamp > 0) formatEpochMsToIso(timeStamp) else null,
    isDeleted = isDeleted,
    masterUuid = masterUuid,
    clientUuid = clientUuid,
    procedureUuids = procedureUuids,
    direction = direction,
    messageText = messageText,
    date = date.toString(),
    time = time.toString(),
    status = status,
    parentRequestUuid = parentRequestUuid,
    rejectReason = rejectReason
)
