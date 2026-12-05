package com.example.idem.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.idem.AppState
import com.example.idem.data.AppInfo
import com.example.idem.data.Defaults
import com.example.idem.data.Label
import com.example.idem.util.Dates
import com.example.idem.util.Updater
import java.io.File
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------- Record modal ----------------

@Composable
fun RecordDialog(state: AppState) {
    var hourText by remember { mutableStateOf("") }
    var minuteText by remember { mutableStateOf("") }

    val isEditing = state.editingRecordId != null

    LaunchedEffect(Unit) {
        // Editing: default the time to the record's own time, not now.
        val rec = state.editingRecord()
        if (rec != null) {
            val c = Calendar.getInstance().apply { timeInMillis = rec.timestamp }
            hourText = Dates.pad2(c.get(Calendar.HOUR_OF_DAY))
            minuteText = Dates.pad2(c.get(Calendar.MINUTE))
        }
    }

    Modal(onDismiss = { state.closeRecordModal() }) {
        Text(
            if (isEditing) "✏️ Edit Record" else "📌 Add Record",
            color = Ui.TextHi,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(18.dp))

        Text("Main label", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        AppButton(
            text = state.selectedMain?.let { "● ${it.name}" } ?: "Select main label",
            onClick = {
                state.labelPickerType = "main"
                state.showLabelPicker = true
            },
            container = Ui.Btn
        )

        val currentMain = state.selectedMain
        Spacer(Modifier.height(14.dp))
        Text("Sub-label", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        AppButton(
            text = state.selectedSub?.let { "● ${it.name}" }
                ?: if (currentMain == null) "Choose a main label first" else "Select sub-label",
            onClick = {
                if (currentMain == null) {
                    state.alert("Choose a main label first.")
                } else {
                    state.labelPickerType = "sub"
                    state.showLabelPicker = true
                }
            },
            container = if (currentMain == null) Ui.Panel2 else Ui.Btn,
            enabled = currentMain != null
        )
        Text(
            if (currentMain == null) {
                "Sub-labels become available after choosing a main label."
            } else {
                "Optional · showing sub-labels for \"${currentMain.name}\" only."
            },
            color = Ui.TextLow,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(Modifier.height(14.dp))
        Text(
            if (isEditing) "Record time" else "Record time (leave blank to use now)",
            color = Ui.TextMid,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTextField(
                hourText,
                { hourText = it.filter { c -> c.isDigit() }.take(2) },
                Modifier.width(72.dp),
                placeholder = "HH",
                keyboardType = KeyboardType.Number
            )
            Text(":", color = Ui.TextMid, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 8.dp))
            AppTextField(
                minuteText,
                { minuteText = it.filter { c -> c.isDigit() }.take(2) },
                Modifier.width(72.dp),
                placeholder = "MM",
                keyboardType = KeyboardType.Number
            )
        }
        Text(
            "Use two digits, e.g. 08:05. Hour 00–23, minute 00–59.",
            color = Ui.TextLow,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 5.dp)
        )

        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton(
                "Save",
                onClick = {
                    val err = state.saveRecord(hourText, minuteText)
                    if (err != null) state.alert(err)
                },
                container = Ui.Primary,
                modifier = Modifier.weight(1f),
                textSize = 15,
                bold = true
            )
            AppButton(
                "Cancel",
                onClick = { state.closeRecordModal() },
                container = Ui.Btn,
                modifier = Modifier.weight(1f),
                textSize = 15
            )
        }
    }
}

// ---------------- Week calendar event ----------------

@Composable
fun CalendarEventDialog(state: AppState) {
    val editing = state.editingCalendarEvent()
    val isEditing = editing != null
    val context = LocalContext.current

    val startBase = state.pendingCalendarStart ?: editing?.start ?: System.currentTimeMillis()
    val endBase = editing?.end ?: (startBase + 60 * 60 * 1000L)
    val startCal = Calendar.getInstance().apply { timeInMillis = startBase }
    val endCal = Calendar.getInstance().apply { timeInMillis = endBase }
    var name by remember { mutableStateOf(editing?.subName ?: "") }
    var location by remember { mutableStateOf(editing?.location ?: "") }
    var remind by remember { mutableStateOf(editing?.remind ?: false) }
    var startHour by remember { mutableStateOf(Dates.pad2(startCal.get(Calendar.HOUR_OF_DAY))) }
    var startMinute by remember { mutableStateOf(Dates.pad2(startCal.get(Calendar.MINUTE))) }
    var endHour by remember { mutableStateOf(Dates.pad2(endCal.get(Calendar.HOUR_OF_DAY))) }
    var endMinute by remember { mutableStateOf(Dates.pad2(endCal.get(Calendar.MINUTE))) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* ignored; toggle still applies, notification just won't show if denied */ }

    Modal(onDismiss = { state.closeCalendarEventModal() }) {
        Text(if (isEditing) "✏️ Edit Event" else "📅 Add Event", color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))

        Text("Category", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.weekMainLabels.forEach { label ->
                WeekLabelChip(label, label.name == state.selectedWeekMain?.name) {
                    state.selectedWeekMain = label
                }
            }
        }
        Text(
            "＋ 管理分类",
            Modifier.clickable { state.showWeekCategoryDialog = true }.padding(top = 4.dp),
            color = Ui.Primary,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(14.dp))
        Text("Name", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        AppTextField(name, { name = it }, Modifier.fillMaxWidth(), placeholder = "e.g. 数学期中考试")

        Spacer(Modifier.height(14.dp))
        Text("Location (optional)", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        AppTextField(location, { location = it }, Modifier.fillMaxWidth(), placeholder = "@综合一号教学楼354")

        Spacer(Modifier.height(14.dp))
        Text("Start time", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTextField(
                startHour,
                { startHour = it.filter { c -> c.isDigit() }.take(2) },
                Modifier.width(72.dp),
                placeholder = "HH",
                keyboardType = KeyboardType.Number
            )
            Text(":", color = Ui.TextMid, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 8.dp))
            AppTextField(
                startMinute,
                { startMinute = it.filter { c -> c.isDigit() }.take(2) },
                Modifier.width(72.dp),
                placeholder = "MM",
                keyboardType = KeyboardType.Number
            )
        }

        Spacer(Modifier.height(14.dp))
        Text("End time", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTextField(
                endHour,
                { endHour = it.filter { c -> c.isDigit() }.take(2) },
                Modifier.width(72.dp),
                placeholder = "HH",
                keyboardType = KeyboardType.Number
            )
            Text(":", color = Ui.TextMid, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 8.dp))
            AppTextField(
                endMinute,
                { endMinute = it.filter { c -> c.isDigit() }.take(2) },
                Modifier.width(72.dp),
                placeholder = "MM",
                keyboardType = KeyboardType.Number
            )
        }
        Text(
            "Use two digits, e.g. 08:05. Hour 00–23, minute 00–59.",
            color = Ui.TextLow,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 5.dp)
        )

        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().clickable {
                if (!remind && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                remind = !remind
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (remind) "🔔" else "🔕", fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Text("开始前 30 分钟提醒", color = if (remind) Ui.Primary else Ui.TextMid, fontSize = 13.sp)
        }

        if (isEditing) {
            Spacer(Modifier.height(14.dp))
            AppButton(
                "🗑 Delete event",
                onClick = {
                    state.askConfirm("Delete this event?") {
                        state.editingEventId?.let { state.deleteCalendarEvent(it) }
                        state.closeCalendarEventModal()
                    }
                },
                container = Ui.Red,
                modifier = Modifier.fillMaxWidth(),
                textSize = 14
            )
        }

        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton(
                "Save",
                onClick = {
                    val err = state.saveCalendarEvent(name, startHour, startMinute, endHour, endMinute, location, remind)
                    if (err != null) state.alert(err)
                },
                container = Ui.Primary,
                modifier = Modifier.weight(1f),
                textSize = 15,
                bold = true
            )
            AppButton(
                "Cancel",
                onClick = { state.closeCalendarEventModal() },
                container = Ui.Btn,
                modifier = Modifier.weight(1f),
                textSize = 15
            )
        }
    }
}

@Composable
private fun WeekLabelChip(label: Label, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Ui.PrimarySoft else Ui.Btn)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Ui.parse(label.color))
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label.name,
            color = if (selected) Ui.Primary else Ui.TextMid,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun EventPickerDialog(state: AppState) {
    Modal(onDismiss = { state.closeEventPicker() }) {
        Text("Select event", color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "These events overlap. Tap one to edit it.",
            color = Ui.TextLow,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(10.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .verticalScroll(rememberScrollState())
        ) {
            state.pickerEvents.forEach { ev ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val id = ev.id
                            state.closeEventPicker()
                            state.openEditCalendarEvent(id)
                        }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Ui.parse(ev.mainColor))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ev.subName.ifEmpty { ev.mainName }, color = Ui.TextHi, fontSize = 14.sp)
                        Text(
                            "${Dates.hhmm(ev.start)} – ${Dates.hhmm(ev.end)} · ${ev.mainName}",
                            color = Ui.TextLow,
                            fontSize = 12.sp
                        )
                    }
                    Text("✎", color = Ui.Primary, fontSize = 16.sp)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        AppButton("Close", onClick = { state.closeEventPicker() }, container = Ui.Btn, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun WeekCategoryDialog(state: AppState) {
    var newName by remember { mutableStateOf("") }
    var newColor by remember { mutableStateOf("#60a5fa") }
    var showNewPalette by remember { mutableStateOf(false) }

    Modal(onDismiss = { state.showWeekCategoryDialog = false }) {
        Text("Manage Categories", color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Add, rename, recolor or delete week categories.",
            color = Ui.TextLow,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(10.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .verticalScroll(rememberScrollState())
        ) {
            state.weekMainLabels.forEachIndexed { idx, label ->
                WeekCategoryRow(label, idx, state)
            }

            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AppTextField(newName, { newName = it }, Modifier.weight(1f), placeholder = "New category name")
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Ui.parse(newColor))
                        .clickable { showNewPalette = !showNewPalette }
                )
                Spacer(Modifier.width(8.dp))
                AppButton("＋ Add", onClick = {
                    val err = state.addWeekCategory(newName, newColor)
                    if (err != null) state.alert(err) else newName = ""
                }, container = Ui.Green, textSize = 13)
            }
            if (showNewPalette) {
                Spacer(Modifier.height(8.dp))
                PaletteGrid(newColor) { hex -> newColor = hex }
            }
        }

        Spacer(Modifier.height(18.dp))
        AppButton("Close", onClick = { state.showWeekCategoryDialog = false }, container = Ui.Btn, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun WeekCategoryRow(label: Label, idx: Int, state: AppState) {
    var showPalette by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf(label.name) }

    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Ui.parse(label.color))
                    .clickable { showPalette = !showPalette }
            )
            Spacer(Modifier.width(10.dp))

            if (editing) {
                AppTextField(editText, { editText = it }, Modifier.weight(1f))
                Text(
                    "✓",
                    Modifier
                        .clickable {
                            val err = state.renameWeekCategory(idx, editText)
                            if (err != null) state.alert(err) else editing = false
                        }
                        .padding(start = 8.dp),
                    color = Ui.Green,
                    fontSize = 18.sp
                )
            } else {
                Text(label.name, Modifier.weight(1f), color = Ui.TextHi, fontSize = 14.sp)
                Text(
                    "✎",
                    Modifier.clickable { editing = true; editText = label.name }.padding(start = 8.dp),
                    color = Ui.TextMid,
                    fontSize = 16.sp
                )
            }

            Spacer(Modifier.width(8.dp))
            Text(
                "✕",
                Modifier.clickable {
                    state.askConfirm("Delete the category \"${label.name}\"?") {
                        state.deleteWeekCategory(idx)
                    }
                },
                color = Ui.Red,
                fontSize = 16.sp
            )
        }
        if (showPalette) {
            Spacer(Modifier.height(8.dp))
            PaletteGrid(label.color) { hex -> state.setWeekCategoryColor(idx, hex) }
        }
    }
}

// ---------------- Label picker ----------------

@Composable
fun LabelPickerDialog(state: AppState) {
    val type = state.labelPickerType
    val main = state.selectedMain
    val all = if (type == "main") state.mainLabels else state.subLabels
    val list = if (type == "main") state.mainLabels else state.subLabelsFor(main)
    val unassigned = if (type == "sub") state.unassignedSubLabels() else emptyList()
    var newName by remember { mutableStateOf("") }
    var newColor by remember { mutableStateOf("#60a5fa") }
    var showNewPalette by remember { mutableStateOf(false) }

    Modal(onDismiss = { state.showLabelPicker = false }) {
        Text(
            if (type == "main") "Select Main Label" else "Sub-labels · ${main?.name ?: ""}",
            color = Ui.TextHi,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (type == "main") {
                "Tap a name to select · tap a swatch to recolor · ✎ rename · ✕ delete"
            } else {
                "Showing sub-labels for \"${main?.name ?: ""}\". Tap a name to select."
            },
            color = Ui.TextLow,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(10.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Ui.Border, RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            if (type == "sub" && list.isEmpty()) {
                Text(
                    "No sub-labels for \"${main?.name ?: ""}\" yet. Add one below.",
                    color = Ui.TextLow,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            }
            list.forEach { label ->
                val idx = all.indexOfFirst { it.name == label.name && it.parent == label.parent }
                if (idx >= 0) LabelRow(label, idx, type, state)
            }

            // Legacy sub-labels saved before parents existed. Tapping one links
            // it to the currently selected main label and selects it.
            if (unassigned.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Unassigned · tap to link to \"${main?.name ?: ""}\"",
                    color = Ui.TextLow,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
                unassigned.forEach { label ->
                    val idx = all.indexOfFirst { it.name == label.name && it.parent.isEmpty() }
                    if (idx >= 0) LabelRow(label, idx, type, state)
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTextField(newName, { newName = it }, Modifier.weight(1f), placeholder = "New label name")
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Ui.parse(newColor))
                        .clickable { showNewPalette = !showNewPalette }
                )
                Spacer(Modifier.width(8.dp))
                AppButton("＋ Add", onClick = {
                    val err = state.addLabel(type, newName, newColor)
                    if (err != null) state.alert(err) else newName = ""
                }, container = Ui.Green, textSize = 13)
            }
            if (showNewPalette) {
                Spacer(Modifier.height(8.dp))
                PaletteGrid(newColor) { hex -> newColor = hex }
            }
        }

        Spacer(Modifier.height(18.dp))
        AppButton("Close", onClick = { state.showLabelPicker = false }, container = Ui.Btn, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LabelRow(label: Label, idx: Int, type: String, state: AppState) {
    var showPalette by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf(label.name) }

    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Ui.parse(label.color))
                    .clickable { showPalette = !showPalette }
            )
            Spacer(Modifier.width(10.dp))

            if (editing) {
                AppTextField(editText, { editText = it }, Modifier.weight(1f))
                Text(
                    "✓",
                    Modifier
                        .clickable {
                            val err = state.renameLabel(type, idx, editText)
                            if (err != null) state.alert(err) else editing = false
                        }
                        .padding(start = 8.dp),
                    color = Ui.Green,
                    fontSize = 18.sp
                )
            } else {
                Text(
                    label.name,
                    Modifier
                        .weight(1f)
                        .clickable {
                            if (type == "main") state.selectMain(label) else state.selectSub(label)
                            state.showLabelPicker = false
                        },
                    color = Ui.TextHi,
                    fontSize = 14.sp
                )
                Text(
                    "✎",
                    Modifier
                        .clickable { editing = true; editText = label.name }
                        .padding(start = 8.dp),
                    color = Ui.TextMid,
                    fontSize = 16.sp
                )
            }

            Spacer(Modifier.width(8.dp))
            Text(
                "✕",
                Modifier.clickable {
                    state.askConfirm("Delete the label \"${label.name}\"?") { state.deleteLabel(type, idx) }
                },
                color = Ui.Red,
                fontSize = 16.sp
            )
        }
        if (showPalette) {
            Spacer(Modifier.height(8.dp))
            PaletteGrid(label.color) { hex -> state.setLabelColor(type, idx, hex) }
        }
    }
}

@Composable
private fun PaletteGrid(selected: String, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Defaults.palette.chunked(8).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { hex ->
                    val isSel = hex.lowercase() == selected.lowercase()
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Ui.parse(hex))
                            .then(
                                if (isSel) Modifier.border(2.dp, Ui.TextHi.copy(alpha = 0.7f), RoundedCornerShape(7.dp))
                                else Modifier
                            )
                            .clickable { onPick(hex) }
                    )
                }
            }
        }
    }
}

// ---------------- Settings ----------------

@Composable
fun SettingsPanel(state: AppState) {
    var showExport by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("⚙ Settings", color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Version ${AppInfo.VERSION} · data schema ${AppInfo.SCHEMA_VERSION}",
            color = Ui.TextLow,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(18.dp))

        AppButton(
            "🔄 Check for updates",
            onClick = {
                busy = "Checking…"
                scope.launch {
                    val release = withContext(Dispatchers.IO) { Updater.latestRelease() }
                    busy = null
                    when {
                        release == null -> state.alert("Could not reach the update server. Check your connection.")
                        release.apkUrl == null -> state.alert("Latest version ${release.version} has no APK to download yet.")
                        !Updater.isNewer(release.version, AppInfo.VERSION) -> state.alert("You're up to date (v${AppInfo.VERSION}).")
                        else -> state.askConfirm("New version ${release.version} is available (current ${AppInfo.VERSION}). Download and install?") {
                            scope.launch {
                                val file = File(context.cacheDir, "update.apk")
                                busy = "Downloading… 0%"
                                val ok = withContext(Dispatchers.IO) {
                                    Updater.downloadApk(release.apkUrl, file) { pct -> busy = "Downloading… $pct%" }
                                }
                                busy = null
                                if (ok) Updater.install(context, file) else state.alert("Download failed. Please try again.")
                            }
                        }
                    }
                }
            },
            container = Ui.PrimarySoft,
            modifier = Modifier.fillMaxWidth(),
            enabled = busy == null
        )
        if (busy != null) {
            Text(
                busy!!,
                color = Ui.TextMid,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(12.dp))
        AppButton(
            "🧹 Clear all data",
            onClick = {
                state.askConfirm("Clear all data? Labels, records and habits will be deleted.") {
                    state.clearAll()
                    state.alert("All local data cleared.")
                }
            },
            container = Ui.Btn,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        AppButton("📤 Export backup", onClick = { showExport = true }, container = Ui.Btn, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        AppButton("📥 Import backup", onClick = { showImport = true }, container = Ui.Btn, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(18.dp))
        Text("Schedule", color = Ui.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        ScheduleSection(state)

        Spacer(Modifier.height(20.dp))
    }

    if (showExport) ExportDialog(state) { showExport = false }
    if (showImport) ImportDialog(state) { showImport = false }
}

@Composable
private fun ScheduleSection(state: AppState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val n = withContext(Dispatchers.IO) { state.importSystemCalendar(context) }
                state.alert(if (n <= 0) "No calendar events found." else "Imported $n schedule events.")
            }
        } else {
            state.alert("Calendar permission was denied.")
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (text.isNullOrBlank()) {
                    state.alert("Could not read the file.")
                } else {
                    val n = if (text.trimStart().startsWith("BEGIN:VCALENDAR", ignoreCase = true)) {
                        state.importScheduleIcs(text)
                    } else {
                        state.importScheduleJson(text)
                    }
                    state.alert(
                        when {
                            n < 0 -> "Import failed: not valid JSON."
                            n == 0 -> "No events found in the file."
                            else -> "Imported $n schedule events."
                        }
                    )
                }
            }
        }
    }

    fun share(text: String, mime: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Export schedule"))
    }

    fun importSystem() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            scope.launch {
                val n = withContext(Dispatchers.IO) { state.importSystemCalendar(context) }
                state.alert(if (n <= 0) "No calendar events found." else "Imported $n schedule events.")
            }
        } else {
            permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    AppButton(
        "🔄 一键导入系统日程",
        onClick = { importSystem() },
        container = Ui.PrimarySoft,
        modifier = Modifier.fillMaxWidth(),
        textSize = 13
    )
    Spacer(Modifier.height(10.dp))
    AppButton(
        "📥 导入日程文件 (.ics / .json)",
        onClick = { fileLauncher.launch(arrayOf("*/*")) },
        container = Ui.Btn,
        modifier = Modifier.fillMaxWidth(),
        textSize = 13
    )
    Spacer(Modifier.height(10.dp))
    AppButton(
        "📤 导出日程 (.ics)",
        onClick = { share(state.exportScheduleIcs(), "text/calendar") },
        container = Ui.Btn,
        modifier = Modifier.fillMaxWidth(),
        textSize = 13
    )
    Spacer(Modifier.height(10.dp))
    AppButton(
        "📤 导出日程 (.json)",
        onClick = { share(state.exportScheduleJson(), "application/json") },
        container = Ui.Btn,
        modifier = Modifier.fillMaxWidth(),
        textSize = 13
    )
    Spacer(Modifier.height(10.dp))
    AppButton(
        "🧹 清空日程",
        onClick = {
            state.askConfirm("Clear all schedule events?") {
                state.clearSchedule()
                state.alert("Schedule cleared.")
            }
        },
        container = Ui.Btn,
        modifier = Modifier.fillMaxWidth(),
        textSize = 13
    )
}

@Composable
private fun ExportDialog(state: AppState, onClose: () -> Unit) {
    val context = LocalContext.current
    val json = remember { state.exportJson() }

    Modal(onDismiss = onClose) {
        Text("📤 Export Backup", color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("Your versioned backup JSON is ready. Copy it or share it.", color = Ui.TextLow, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(14.dp))
                .background(Ui.Panel2)
                .padding(12.dp)
        ) {
            Text(json, color = Ui.TextMid, fontSize = 11.sp)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton("Copy", onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("backup", json))
                state.alert("Copied to clipboard.")
            }, container = Ui.Primary, modifier = Modifier.weight(1f))
            AppButton("Share", onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, json)
                }
                context.startActivity(Intent.createChooser(intent, "Export backup"))
            }, container = Ui.Btn, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        AppButton("Close", onClick = onClose, container = Ui.Btn, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ImportDialog(state: AppState, onClose: () -> Unit) {
    var text by remember { mutableStateOf("") }

    Modal(onDismiss = onClose) {
        Text("📥 Import Backup", color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(
            "Paste a previously exported JSON backup. Importing replaces all current data.",
            color = Ui.TextLow,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(10.dp))
        AppTextField(
            text,
            { text = it },
            Modifier.fillMaxWidth().height(160.dp),
            placeholder = "Paste JSON here…",
            singleLine = false
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton("Import", onClick = {
                state.askConfirm("Importing will overwrite all current data. Continue?") {
                    val err = state.importJson(text)
                    if (err != null) {
                        state.alert(err)
                    } else {
                        state.alert("Import complete.")
                        onClose()
                    }
                }
            }, container = Ui.Primary, modifier = Modifier.weight(1f), bold = true)
            AppButton("Cancel", onClick = onClose, container = Ui.Btn, modifier = Modifier.weight(1f))
        }
    }
}
