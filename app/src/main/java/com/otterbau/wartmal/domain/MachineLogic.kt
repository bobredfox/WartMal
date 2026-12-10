package com.otterbau.wartmal.domain

const val MAX_FIELD_LENGTH = 120
const val MAX_DESCRIPTION_LENGTH = 1000
const val MAX_NOTE_LENGTH = 1000
const val MAX_HISTORY_ENTRIES = 500

fun requireValidText(value: String, field: String, maxLength: Int) {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) throw WartMalException("$field must not be blank")
    if (trimmed.length > maxLength) {
        throw WartMalException("$field must be at most $maxLength characters")
    }
}

fun requireValidOptionalText(value: String, field: String, maxLength: Int) {
    if (value.isNotBlank() && value.trim().length > maxLength) {
        throw WartMalException("$field must be at most $maxLength characters")
    }
}

fun requireValidDescription(description: String) {
    if (description.length > MAX_DESCRIPTION_LENGTH) {
        throw WartMalException("Check description must be at most $MAX_DESCRIPTION_LENGTH characters")
    }
}

fun requireValidNote(note: String) {
    if (note.length > MAX_NOTE_LENGTH) {
        throw WartMalException("Check note must be at most $MAX_NOTE_LENGTH characters")
    }
}

fun newMachine(
    name: String,
    serialNumber: String,
    location: String,
    locationPoint: GeoPoint?
): Machine {
    requireValidText(name, "Machine name", MAX_FIELD_LENGTH)
    requireValidOptionalText(serialNumber, "Serial number", MAX_FIELD_LENGTH)
    requireValidOptionalText(location, "Location", MAX_FIELD_LENGTH)
    return Machine(
        name = name.trim(),
        serialNumber = serialNumber.trim(),
        location = location.trim(),
        locationPoint = locationPoint
    )
}

fun newCheck(
    title: String,
    description: String,
    recurrence: RecurrenceInterval,
    now: Long
): Check {
    requireValidText(title, "Check title", MAX_FIELD_LENGTH)
    requireValidDescription(description)
    return Check(
        title = title.trim(),
        description = description.trim(),
        recurrence = recurrence,
        nextDueAt = recurrence.nextDue(now)
    )
}

fun updatedCheck(
    machine: Machine,
    checkId: String,
    title: String,
    description: String,
    recurrence: RecurrenceInterval,
    now: Long
): Check? {
    requireValidText(title, "Check title", MAX_FIELD_LENGTH)
    requireValidDescription(description)
    val current = machine.checks.find { it.id == checkId } ?: return null
    val nextDueAt = when {
        recurrence == RecurrenceInterval.NONE -> null
        current.status == CheckStatus.PENDING && current.nextDueAt != null ->
            current.nextDueAt

        else -> recurrence.nextDue(current.performedAt ?: now)
    }
    return current.copy(
        title = title.trim(),
        description = description.trim(),
        recurrence = recurrence,
        nextDueAt = nextDueAt
    )
}

data class CheckStatusUpdate(
    val check: Check,
    val historyEntry: MaintenanceHistoryEntry?
)

fun checkStatusUpdate(
    machine: Machine,
    checkId: String,
    status: CheckStatus,
    note: String,
    now: Long
): CheckStatusUpdate? {
    requireValidNote(note)
    val current = machine.checks.find { it.id == checkId } ?: return null
    val updated = when (status) {
        CheckStatus.PENDING -> current.copy(
            status = status,
            performedAt = null,
            note = ""
        )

        CheckStatus.PASSED, CheckStatus.FAILED -> {
            val performedAt = if (current.status == status && current.performedAt != null) {
                current.performedAt
            } else {
                now
            }
            if (current.recurrence != RecurrenceInterval.NONE) {
                current.copy(
                    status = CheckStatus.PENDING,
                    performedAt = null,
                    note = "",
                    nextDueAt = current.recurrence.nextDue(performedAt)
                )
            } else {
                current.copy(
                    status = status,
                    performedAt = performedAt,
                    note = note.trim()
                )
            }
        }
    }
    val historyEntry = if (status == CheckStatus.PENDING) {
        null
    } else {
        MaintenanceHistoryEntry(
            checkId = current.id,
            checkTitle = current.title,
            status = status,
            performedAt = updated.performedAt ?: now,
            note = if (current.recurrence != RecurrenceInterval.NONE) note.trim() else updated.note,
            recurrence = current.recurrence
        )
    }
    return CheckStatusUpdate(check = updated, historyEntry = historyEntry)
}
