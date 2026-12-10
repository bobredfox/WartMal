package com.otterbau.wartmal.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [MachineEntity::class, CheckEntity::class, HistoryEntryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WartMalDatabase : RoomDatabase() {
    abstract fun machineDao(): MachineDao
}
