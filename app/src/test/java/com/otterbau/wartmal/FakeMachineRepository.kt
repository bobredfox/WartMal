package com.otterbau.wartmal

import com.otterbau.wartmal.domain.Check
import com.otterbau.wartmal.domain.CheckStatus
import com.otterbau.wartmal.domain.GeoPoint
import com.otterbau.wartmal.domain.Machine
import com.otterbau.wartmal.domain.MachineRepository
import com.otterbau.wartmal.domain.MaintenanceHistoryEntry
import com.otterbau.wartmal.domain.MAX_HISTORY_ENTRIES
import com.otterbau.wartmal.domain.RecurrenceInterval
import com.otterbau.wartmal.domain.WartMalException
import com.otterbau.wartmal.domain.checkStatusUpdate
import com.otterbau.wartmal.domain.newCheck
import com.otterbau.wartmal.domain.newMachine
import com.otterbau.wartmal.domain.updatedCheck
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeMachineRepository : MachineRepository {

    private val machines = mutableListOf<Machine>()
    private val machinesState = MutableStateFlow<List<Machine>>(emptyList())

    private fun publish() {
        machinesState.value = machines.toList()
    }

    override fun observeMachines(): Flow<List<Machine>> = machinesState

    override suspend fun getMachines(): List<Machine> = machines.toList()

    override suspend fun getMachine(id: String): Machine? = machines.find { it.id == id }

    override suspend fun getHistory(machineId: String): List<MaintenanceHistoryEntry> =
        getMachine(machineId)?.history?.sortedByDescending { it.performedAt } ?: emptyList()

    override suspend fun addMachine(
        name: String,
        serialNumber: String,
        location: String,
        locationPoint: GeoPoint?
    ): Machine {
        val machine = newMachine(name, serialNumber, location, locationPoint)
        machines.add(machine)
        publish()
        return machine
    }

    override suspend fun updateMachine(machine: Machine) {
        val index = machines.indexOfFirst { it.id == machine.id }
        if (index >= 0) {
            machines[index] = machine
            publish()
        }
    }

    override suspend fun deleteMachine(id: String) {
        machines.removeAll { it.id == id }
        publish()
    }

    override suspend fun addCheck(
        machineId: String,
        title: String,
        description: String,
        recurrence: RecurrenceInterval,
        now: Long
    ): Check {
        val machine = getMachine(machineId) ?: throw WartMalException("Machine not found")
        val check = newCheck(title, description, recurrence, now)
        replaceMachine(machine.copy(checks = machine.checks + check))
        return check
    }

    override suspend fun updateCheck(
        machineId: String,
        checkId: String,
        title: String,
        description: String,
        recurrence: RecurrenceInterval,
        now: Long
    ): Boolean {
        val machine = getMachine(machineId) ?: return false
        val updated = updatedCheck(machine, checkId, title, description, recurrence, now)
            ?: return false
        replaceMachine(machine.copy(checks = machine.checks.map { if (it.id == checkId) updated else it }))
        return true
    }

    override suspend fun updateCheckStatus(
        machineId: String,
        checkId: String,
        status: CheckStatus,
        note: String,
        now: Long
    ): Boolean {
        val machine = getMachine(machineId) ?: return false
        val update = checkStatusUpdate(machine, checkId, status, note, now) ?: return false
        val history = update.historyEntry?.let { entry ->
            (machine.history + entry).takeLast(MAX_HISTORY_ENTRIES)
        } ?: machine.history
        replaceMachine(
            machine.copy(
                checks = machine.checks.map { if (it.id == checkId) update.check else it },
                history = history
            )
        )
        return true
    }

    override suspend fun deleteCheck(machineId: String, checkId: String) {
        val index = machines.indexOfFirst { it.id == machineId }
        if (index >= 0) {
            machines[index] = machines[index].copy(
                checks = machines[index].checks.filterNot { it.id == checkId }
            )
            publish()
        }
    }

    private fun replaceMachine(machine: Machine) {
        val index = machines.indexOfFirst { it.id == machine.id }
        if (index >= 0) machines[index] = machine
        publish()
    }
}
