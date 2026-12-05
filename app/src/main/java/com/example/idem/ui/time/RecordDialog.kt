package com.example.idem.ui.time

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.core.Dates
import com.example.idem.data.model.LabelKind
import com.example.idem.ui.Ui
import com.example.idem.ui.components.AppButton
import com.example.idem.ui.components.AppTextField
import com.example.idem.ui.components.Modal
import java.util.Calendar

@Composable
fun RecordDialog(vm: TimeViewModel) {
    var hourText by remember { mutableStateOf("") }
    var minuteText by remember { mutableStateOf("") }
    var showLabelPicker by remember { mutableStateOf(false) }
    var pickerKind by remember { mutableStateOf(LabelKind.Main) }

    val isEditing = vm.dialog is RecordDialogState.Edit
    val currentMain = vm.selectedMain

    LaunchedEffect(Unit) {
        // Editing: default the time to the record's own time, not now.
        val record = vm.editingRecord()
        if (record != null) {
            val c = Calendar.getInstance().apply { timeInMillis = record.timestamp }
            hourText = Dates.pad2(c.get(Calendar.HOUR_OF_DAY))
            minuteText = Dates.pad2(c.get(Calendar.MINUTE))
        }
    }

    Modal(onDismiss = { vm.closeRecordDialog() }) {
        Text(
            if (isEditing) "✏️ Edit Record" else "📌 Add Record",
            color = Ui.TextHi,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(18.dp))

        Text("Main label", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        AppButton(
            text = vm.selectedMain?.let { "● ${it.name}" } ?: "Select main label",
            onClick = {
                pickerKind = LabelKind.Main
                showLabelPicker = true
            },
            container = Ui.Btn,
        )

        Spacer(Modifier.height(14.dp))
        Text("Sub-label", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        AppButton(
            text = vm.selectedSub?.let { "● ${it.name}" }
                ?: if (currentMain == null) "Choose a main label first" else "Select sub-label",
            onClick = {
                if (currentMain == null) {
                    pickerKind = LabelKind.Main
                    showLabelPicker = true
                } else {
                    pickerKind = LabelKind.Sub
                    showLabelPicker = true
                }
            },
            container = if (currentMain == null) Ui.Panel2 else Ui.Btn,
            enabled = currentMain != null,
        )
        Text(
            if (currentMain == null) {
                "Sub-labels become available after choosing a main label."
            } else {
                "Optional · showing sub-labels for \"${currentMain.name}\" only."
            },
            color = Ui.TextLow,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp),
        )

        Spacer(Modifier.height(14.dp))
        Text(
            if (isEditing) "Record time" else "Record time (leave blank to use now)",
            color = Ui.TextMid,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTextField(
                hourText,
                { hourText = it.filter { c -> c.isDigit() }.take(2) },
                Modifier.width(72.dp),
                placeholder = "HH",
                keyboardType = KeyboardType.Number,
            )
            Text(":", color = Ui.TextMid, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 8.dp))
            AppTextField(
                minuteText,
                { minuteText = it.filter { c -> c.isDigit() }.take(2) },
                Modifier.width(72.dp),
                placeholder = "MM",
                keyboardType = KeyboardType.Number,
            )
        }
        Text(
            "Use two digits, e.g. 08:05. Hour 00–23, minute 00–59.",
            color = Ui.TextLow,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 5.dp),
        )

        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton(
                "Save",
                onClick = { vm.saveRecord(hourText, minuteText) },
                container = Ui.Primary,
                modifier = Modifier.weight(1f),
                textSize = 15,
                bold = true,
            )
            AppButton(
                "Cancel",
                onClick = { vm.closeRecordDialog() },
                container = Ui.Btn,
                modifier = Modifier.weight(1f),
                textSize = 15,
            )
        }
    }

    if (showLabelPicker) {
        LabelPickerDialog(vm, pickerKind) { showLabelPicker = false }
    }
}
