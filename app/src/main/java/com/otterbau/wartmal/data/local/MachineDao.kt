package com.otterbau.wartmal.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MachineDao {

    @Transaction
    @Query("SELECT * FROM machines ORDER BY name")
    fun observeAll(): Flow<List<MachineWithRelations>>

    @Transaction
    @Query("SELECT * FROM machines WHERE id = :id")
    suspend fun getById(id: String): MachineWithRelations?

    @Query("SELECT COUNT(*) FROM machines")
    suspend fun machineCount(): Int

    @Query("SELECT * FROM history WHERE machineId = :machineId ORDER BY performedAt DESC")
    suspend fun getHistory(machineId: String): List<HistoryEntryEntity>

    @Insert
    suspend fun insertMachine(machine: MachineEntity)

    @Update
    suspend fun updateMachine(machine: MachineEntity)

    @Query("DELETE FROM machines WHERE id = :id")
    suspend fun deleteMachine(id: String)

    @Insert
    suspend fun insertCheck(check: CheckEntity)

    @Update
    suspend fun updateCheck(check: CheckEntity)

    @Query("DELETE FROM checks WHERE machineId = :machineId AND id = :checkId")
    suspend fun deleteCheck(machineId: String, checkId: String)

    @Insert
    suspend fun insertHistory(entries: List<HistoryEntryEntity>)

    @Query(
        "DELETE FROM history WHERE machineId = :machineId AND id NOT IN " +
            "(SELECT id FROM history WHERE machineId = :machineId ORDER BY performedAt DESC LIMIT :limit)"
    )
    suspend fun trimHistory(machineId: String, limit: Int)

    @Transaction
    suspend fun insertSeed(
        machines: List<MachineEntity>,
        checks: List<CheckEntity>,
        history: List<HistoryEntryEntity>
    ) {
        insertMachines(machines)
        insertChecks(checks)
        insertHistory(history)
    }

    @Insert
    suspend fun insertMachines(machines: List<MachineEntity>)

    @Insert
    suspend fun insertChecks(checks: List<CheckEntity>)
}
