package com.example.idem.domain

import com.example.idem.core.Dates
import java.util.Calendar

sealed interface RecordTimeResult {
    data class Ok(val millis: Long) : RecordTimeResult
    data class Invalid(val message: String) : RecordTimeResult
}

/**
 * Validates the two text fields of the record dialog and resolves them to a
 * timestamp. Kept out of the ViewModel so every rule is unit-tested once.
 */
object RecordTimeInput {
    fun resolve(
        hourText: String,
        minuteText: String,
        viewDateMillis: Long,
        nowMillis: Long,
    ): RecordTimeResult {
        val hasHour = hourText.isNotBlank()
        val hasMinute = minuteText.isNotBlank()
        if (hasHour != hasMinute) {
            return RecordTimeResult.Invalid(
                "Fill in both hour and minute, or leave both empty to use the current time.",
            )
        }

        if (!hasHour) {
            if (Dates.isSameDay(viewDateMillis, nowMillis)) {
                return RecordTimeResult.Ok(nowMillis)
            }
            val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
            return RecordTimeResult.Ok(
                Dates.atTime(
                    viewDateMillis,
                    now.get(Calendar.HOUR_OF_DAY),
                    now.get(Calendar.MINUTE),
                ),
            )
        }

        val hour = hourText.toIntOrNull()
        val minute = minuteText.toIntOrNull()
        if (hour == null || minute == null || hour !in 0..23 || minute !in 0..59) {
            return RecordTimeResult.Invalid("Invalid time: hour 00–23, minute 00–59.")
        }
        return RecordTimeResult.Ok(Dates.atTime(viewDateMillis, hour, minute))
    }
}
