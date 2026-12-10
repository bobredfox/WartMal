package com.otterbau.wartmal.data

import com.otterbau.wartmal.domain.Check
import com.otterbau.wartmal.domain.CheckStatus
import com.otterbau.wartmal.domain.GeoPoint
import com.otterbau.wartmal.domain.Machine
import com.otterbau.wartmal.domain.MaintenanceHistoryEntry
import com.otterbau.wartmal.domain.RecurrenceInterval

object SeedData {

    private const val DAY_MILLIS = 86_400_000L

    fun machines(now: Long = System.currentTimeMillis()): List<Machine> = listOf(
        Machine(
            name = "CNC Milling Machine A1",
            serialNumber = "CNC-A1-2023-0042",
            location = "Workshop Floor 1 - Bay 3",
            locationPoint = GeoPoint(latitude = 52.520008, longitude = 13.404954),
            checks = listOf(
                Check(
                    title = "Spindle oil level",
                    description = "Check oil level and top up if below min mark.",
                    status = CheckStatus.PASSED,
                    performedAt = now - DAY_MILLIS,
                    note = "Oil level at 3/4, topped up slightly.",
                    recurrence = RecurrenceInterval.WEEKLY,
                    nextDueAt = now - DAY_MILLIS
                ),
                Check(
                    title = "Coolant concentration",
                    description = "Refractometer reading between 8-10%.",
                    status = CheckStatus.PENDING,
                    recurrence = RecurrenceInterval.MONTHLY,
                    nextDueAt = now + 5 * DAY_MILLIS
                ),
                Check(
                    title = "Way covers intact",
                    description = "Inspect for cracks or debris.",
                    status = CheckStatus.FAILED,
                    performedAt = now - 2 * DAY_MILLIS,
                    note = "Crack on left cover, replacement ordered."
                )
            ),
            history = listOf(
                MaintenanceHistoryEntry(
                    checkId = "seed-spindle",
                    checkTitle = "Spindle oil level",
                    status = CheckStatus.PASSED,
                    performedAt = now - DAY_MILLIS,
                    note = "Oil level at 3/4, topped up slightly.",
                    recurrence = RecurrenceInterval.WEEKLY
                ),
                MaintenanceHistoryEntry(
                    checkId = "seed-waycovers",
                    checkTitle = "Way covers intact",
                    status = CheckStatus.FAILED,
                    performedAt = now - 2 * DAY_MILLIS,
                    note = "Crack on left cover, replacement ordered."
                )
            )
        ),
        Machine(
            name = "Hydraulic Press HP-200",
            serialNumber = "HP200-2019-0118",
            location = "Workshop Floor 2 - Bay 1",
            checks = listOf(
                Check(
                    title = "Hydraulic fluid leak",
                    description = "Visual inspection of all seals and hoses.",
                    status = CheckStatus.PASSED,
                    performedAt = now - 43_200_000L,
                    note = "No leaks found.",
                    recurrence = RecurrenceInterval.DAILY,
                    nextDueAt = now - 43_200_000L
                ),
                Check(
                    title = "Emergency stop test",
                    description = "Verify e-stop halts ram within 1 second.",
                    status = CheckStatus.PENDING,
                    recurrence = RecurrenceInterval.WEEKLY,
                    nextDueAt = now + 2 * DAY_MILLIS
                )
            ),
            history = listOf(
                MaintenanceHistoryEntry(
                    checkId = "seed-leak",
                    checkTitle = "Hydraulic fluid leak",
                    status = CheckStatus.PASSED,
                    performedAt = now - 43_200_000L,
                    note = "No leaks found.",
                    recurrence = RecurrenceInterval.DAILY
                )
            )
        ),
        Machine(
            name = "Conveyor Belt CB-7",
            serialNumber = "CB7-2021-0503",
            location = "Packaging Line - Section 4",
            checks = listOf(
                Check(
                    title = "Belt tension",
                    description = "Measure deflection; adjust to spec.",
                    status = CheckStatus.PENDING,
                    recurrence = RecurrenceInterval.MONTHLY,
                    nextDueAt = now + 10 * DAY_MILLIS
                )
            )
        )
    )
}
