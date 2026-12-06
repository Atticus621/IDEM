package com.example.idem.data.service

import com.example.idem.data.local.BackupCodec
import com.example.idem.data.local.BackupFormatException
import com.example.idem.data.local.BackupSnapshot
import com.example.idem.data.local.BackupTooNewException
import com.example.idem.data.model.Defaults
import com.example.idem.data.repository.HabitRepository
import com.example.idem.data.repository.LabelRepository
import com.example.idem.data.repository.OpResult
import com.example.idem.data.repository.RecordRepository
import com.example.idem.data.repository.ScheduleRepository
import com.example.idem.data.repository.UsageRepository

/**
 * Full-app backup / restore / clear.
 *
 * Import parses and validates everything first, then applies it, so a bad file
 * never leaves the app partially overwritten.
 */
class BackupManager(
    private val labels: LabelRepository,
    private val records: RecordRepository,
    private val schedule: ScheduleRepository,
    private val habits: HabitRepository,
    private val usage: UsageRepository,
) {

    fun export(): String = BackupCodec.encode(
        mainLabels = labels.mainLabels.value,
        subLabels = labels.subLabels.value,
        weekLabels = labels.weekLabels.value,
        records = records.records.value,
        events = schedule.events.value,
        dailyTasks = habits.dailyTasks.value,
        positiveTasks = habits.positiveTasks.value,
        negativeBehaviors = habits.negativeBehaviors.value,
        usageDays = usage.days.value,
        habitLabels = labels.habitLabels.value,
    )

    fun import(text: String): OpResult {
        val snapshot: BackupSnapshot = try {
            BackupCodec.decode(text)
        } catch (e: BackupTooNewException) {
            return OpResult.Failure(e.message ?: "Backup is too new for this app.")
        } catch (e: BackupFormatException) {
            return OpResult.Failure(e.message ?: "Import failed: invalid backup format.")
        }

        // Missing label sets (old backups) fall back to defaults; an empty
        // array means the user genuinely had no labels.
        labels.replaceAll(
            main = snapshot.mainLabels ?: Defaults.mainLabels,
            sub = snapshot.subLabels ?: Defaults.subLabels,
            week = snapshot.weekLabels ?: Defaults.weekMainLabels,
            habit = snapshot.habitLabels ?: Defaults.habitLabels,
        )
        records.replaceAll(snapshot.records)
        schedule.replaceAll(snapshot.events)
        habits.replaceAll(snapshot.dailyTasks, snapshot.positiveTasks, snapshot.negativeBehaviors)
        usage.replaceAll(snapshot.usageDays)
        return OpResult.Success
    }

    fun clearAll() {
        labels.resetToDefaults()
        records.replaceAll(emptyList())
        schedule.clear()
        habits.replaceAll(emptyList(), emptyList(), emptyList())
        usage.replaceAll(emptyList())
    }
}
