package com.otterbau.wartmal.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "machines")
data class MachineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val serialNumber: String,
    val location: String,
    val latitude: Double?,
    val longitude: Double?
)

@Entity(
    tableName = "checks",
    foreignKeys = [
        ForeignKey(
            entity = MachineEntity::class,
            parentColumns = ["id"],
            childColumns = ["machineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("machineId")]
)
data class CheckEntity(
    @PrimaryKey val id: String,
    val machineId: String,
    val title: String,
    val description: String,
    val status: String,
    val performedAt: Long?,
    val note: String,
    val recurrence: String,
    val nextDueAt: Long?
)

@Entity(
    tableName = "history",
    foreignKeys = [
        ForeignKey(
            entity = MachineEntity::class,
            parentColumns = ["id"],
            childColumns = ["machineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("machineId")]
)
data class HistoryEntryEntity(
    @PrimaryKey val id: String,
    val machineId: String,
    val checkId: String,
    val checkTitle: String,
    val status: String,
    val performedAt: Long,
    val note: String,
    val recurrence: String
)

data class MachineWithRelations(
    @Embedded val machine: MachineEntity,
    @Relation(parentColumn = "id", entityColumn = "machineId")
    val checks: List<CheckEntity>,
    @Relation(parentColumn = "id", entityColumn = "machineId")
    val history: List<HistoryEntryEntity>
)
