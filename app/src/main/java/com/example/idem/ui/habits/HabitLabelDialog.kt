package com.example.idem.ui.habits

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.idem.ui.components.LabelManagerDialog

/** Add / rename / recolor / delete the Habits-only label set. */
@Composable
fun HabitLabelDialog(vm: HabitsViewModel) {
    val labels by vm.habitLabels.collectAsState()
    LabelManagerDialog(
        title = "Habit Labels",
        subtitle = "Habits use their own labels, separate from Time records.",
        labels = labels,
        addPlaceholder = "e.g. Study, Exercise, Phone",
        onAdd = vm::addHabitLabel,
        onRename = vm::renameHabitLabel,
        onColor = vm::setHabitLabelColor,
        onDelete = vm::deleteHabitLabel,
        onClose = vm::closeLabelManager,
    )
}
