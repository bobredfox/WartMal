package com.otterbau.wartmal.data

import com.otterbau.wartmal.data.local.MachineDao
import com.otterbau.wartmal.data.local.toDomain
import com.otterbau.wartmal.data.local.toEntity
import com.otterbau.wartmal.di.ApplicationScope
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
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Singleton
class RoomMachineRepository @Inject constructor(
    private val machineDao: MachineDao,
    @ApplicationScope externalScope: CoroutineScope
) : MachineRepository {

    init {
        externalScope.launch { seedIfEmpty() }
    }

    private suspend fun seedIfEmpty() {
        if (machineDao.machineCount() == 0) {
            val machines = SeedData.machines()
            machineDao.insertSeed(
                machines = machines.map { it.toEntity() },
                checks = machines.flatMap { machine -> machine.checks.map { it.toEntity(machine.id) } },
                history = machines.flatMap { machine -> machine.history.map { it.toEntity(machine.id) } }
            )
        }
    }

    override fun observeMachines(): Flow<List<Machine>> =
        machineDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getMachines(): List<Machine> = observeMachines().first()

    override suspend fun getMachine(id: String): Machine? =
        machineDao.getById(id)?.toDomain()

    override suspend fun getHistory(machineId: String): List<MaintenanceHistoryEntry> =
        machineDao.getHistory(machineId).map { it.toDomain() }

    override suspend fun addMachine(
        name: String,
        serialNumber: String,
        location: String,
        locationPoint: GeoPoint?
    ): Machine {
        val machine = newMachine(name, serialNumber, location, locationPoint)
        machineDao.insertMachine(machine.toEntity())
        return machine
    }

    override suspend fun updateMachine(machine: Machine) {
        machineDao.updateMachine(machine.toEntity())
    }

    override suspend fun deleteMachine(id: String) {
        machineDao.deleteMachine(id)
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
        machineDao.insertCheck(check.toEntity(machine.id))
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
        machineDao.updateCheck(updated.toEntity(machineId))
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
        machineDao.updateCheck(update.check.toEntity(machineId))
        update.historyEntry?.let { entry ->
            machineDao.insertHistory(listOf(entry.toEntity(machineId)))
            machineDao.trimHistory(machineId, MAX_HISTORY_ENTRIES)
        }
        return true
    }

    override suspend fun deleteCheck(machineId: String, checkId: String) {
        machineDao.deleteCheck(machineId, checkId)
    }
}
