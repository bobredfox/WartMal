package com.otterbau.wartmal.domain

import kotlinx.coroutines.flow.Flow

interface MachineRepository {
    fun observeMachines(): Flow<List<Machine>>

    suspend fun getMachines(): List<Machine>

    suspend fun getMachine(id: String): Machine?

    suspend fun getHistory(machineId: String): List<MaintenanceHistoryEntry>

    suspend fun addMachine(
        name: String,
        serialNumber: String,
        location: String,
        locationPoint: GeoPoint? = null
    ): Machine

    suspend fun updateMachine(machine: Machine)

    suspend fun deleteMachine(id: String)

    suspend fun addCheck(
        machineId: String,
        title: String,
        description: String,
        recurrence: RecurrenceInterval = RecurrenceInterval.NONE,
        now: Long = System.currentTimeMillis()
    ): Check

    suspend fun updateCheck(
        machineId: String,
        checkId: String,
        title: String,
        description: String,
        recurrence: RecurrenceInterval = RecurrenceInterval.NONE,
        now: Long = System.currentTimeMillis()
    ): Boolean

    suspend fun updateCheckStatus(
        machineId: String,
        checkId: String,
        status: CheckStatus,
        note: String = "",
        now: Long = System.currentTimeMillis()
    ): Boolean

    suspend fun deleteCheck(machineId: String, checkId: String)
}
