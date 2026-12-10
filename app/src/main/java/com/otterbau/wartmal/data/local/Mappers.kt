package com.otterbau.wartmal.data.local

import com.otterbau.wartmal.domain.Check
import com.otterbau.wartmal.domain.CheckStatus
import com.otterbau.wartmal.domain.GeoPoint
import com.otterbau.wartmal.domain.Machine
import com.otterbau.wartmal.domain.MaintenanceHistoryEntry
import com.otterbau.wartmal.domain.RecurrenceInterval

fun Machine.toEntity(): MachineEntity = MachineEntity(
    id = id,
    name = name,
    serialNumber = serialNumber,
    location = location,
    latitude = locationPoint?.latitude,
    longitude = locationPoint?.longitude
)

fun MachineWithRelations.toDomain(): Machine = Machine(
    id = machine.id,
    name = machine.name,
    serialNumber = machine.serialNumber,
    location = machine.location,
    locationPoint = machine.latitude?.let { latitude ->
        machine.longitude?.let { longitude -> GeoPoint(latitude, longitude) }
    },
    checks = checks.map { it.toDomain() },
    history = history.map { it.toDomain() }
)

fun Check.toEntity(machineId: String): CheckEntity = CheckEntity(
    id = id,
    machineId = machineId,
    title = title,
    description = description,
    status = status.name,
    performedAt = performedAt,
    note = note,
    recurrence = recurrence.name,
    nextDueAt = nextDueAt
)

fun CheckEntity.toDomain(): Check = Check(
    id = id,
    title = title,
    description = description,
    status = enumValueOf(status),
    performedAt = performedAt,
    note = note,
    recurrence = enumValueOf(recurrence),
    nextDueAt = nextDueAt
)

fun MaintenanceHistoryEntry.toEntity(machineId: String): HistoryEntryEntity = HistoryEntryEntity(
    id = id,
    machineId = machineId,
    checkId = checkId,
    checkTitle = checkTitle,
    status = status.name,
    performedAt = performedAt,
    note = note,
    recurrence = recurrence.name
)

fun HistoryEntryEntity.toDomain(): MaintenanceHistoryEntry = MaintenanceHistoryEntry(
    id = id,
    checkId = checkId,
    checkTitle = checkTitle,
    status = enumValueOf(status),
    performedAt = performedAt,
    note = note,
    recurrence = enumValueOf(recurrence)
)
