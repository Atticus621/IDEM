package com.example.idem.ui.time

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.data.model.Label
import com.example.idem.data.model.LabelKind
import com.example.idem.data.repository.OpResult
import com.example.idem.ui.Ui
import com.example.idem.ui.components.AppButton
import com.example.idem.ui.components.AppTextField
import com.example.idem.ui.components.Modal
import com.example.idem.ui.components.PaletteGrid

/**
 * Select / add / rename / recolor / delete labels for one [kind].
 * All validation lives in [LabelRepository]; this only presents the result.
 */
@Composable
fun LabelPickerDialog(vm: TimeViewModel, kind: LabelKind, onClose: () -> Unit) {
    val mainLabels by vm.mainLabels.collectAsState()
    val subLabels by vm.subLabels.collectAsState()
    val main = vm.selectedMain
    val isMain = kind == LabelKind.Main

    val all = if (isMain) mainLabels else subLabels
    val shown = if (isMain) mainLabels else subLabels.filter { it.parent == main?.name }
    val unassigned = if (isMain) emptyList() else subLabels.filter { it.parent.isEmpty() }

    var newName by remember { mutableStateOf("") }
    var newColor by remember { mutableStateOf("#60a5fa") }
    var showNewPalette by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Modal(onDismiss = onClose) {
        Text(
            if (isMain) "Select Main Label" else "Sub-labels · ${main?.name ?: ""}",
            color = Ui.TextHi,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (isMain) {
                "Tap a name to select · tap a swatch to recolor · ✎ rename · ✕ delete"
            } else {
                "Showing sub-labels for \"${main?.name ?: ""}\". Tap a name to select."
            },
            color = Ui.TextLow,
            fontSize = 11.sp,
        )
        if (error != null) {
            Spacer(Modifier.height(6.dp))
            Text(error!!, color = Ui.Red, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Ui.Border, RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            if (!isMain && shown.isEmpty()) {
                Text(
                    "No sub-labels for \"${main?.name ?: ""}\" yet. Add one below.",
                    color = Ui.TextLow,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            }
            shown.forEach { label ->
                val index = all.indexOfFirst { it.name == label.name && it.parent == label.parent }
                if (index >= 0) {
                    key(label.name, label.parent) {
                        LabelRow(
                            label = label,
                            index = index,
                            kind = kind,
                            vm = vm,
                            onSelect = {
                                if (isMain) vm.selectMain(label) else vm.selectSub(label)
                                onClose()
                            },
                            onError = { error = it },
                        )
                    }
                }
            }

            // Legacy sub-labels saved before parents existed. Tapping one links
            // it to the currently selected main label and selects it.
            if (unassigned.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Unassigned · tap to link to \"${main?.name ?: ""}\"",
                    color = Ui.TextLow,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
                unassigned.forEach { label ->
                    val index = all.indexOfFirst { it.name == label.name && it.parent.isEmpty() }
                    if (index >= 0) {
                        key(label.name, "unassigned") {
                            LabelRow(
                                label = label,
                                index = index,
                                kind = kind,
                                vm = vm,
                                onSelect = {
                                    vm.selectSub(label)
                                    onClose()
                                },
                                onError = { error = it },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppTextField(newName, { newName = it }, Modifier.weight(1f), placeholder = "New label name")
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Ui.parse(newColor))
                        .clickable { showNewPalette = !showNewPalette },
                )
                Spacer(Modifier.width(8.dp))
                AppButton(
                    "＋ Add",
                    onClick = {
                        when (val result = vm.addLabel(kind, newName, newColor)) {
                            is OpResult.Failure -> error = result.message
                            OpResult.Success -> {
                                newName = ""
                                error = null
                            }
                        }
                    },
                    container = Ui.Green,
                    textSize = 13,
                )
            }
            if (showNewPalette) {
                Spacer(Modifier.height(8.dp))
                PaletteGrid(newColor) { hex -> newColor = hex }
            }
        }

        Spacer(Modifier.height(18.dp))
        AppButton("Close", onClick = onClose, container = Ui.Btn, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LabelRow(
    label: Label,
    index: Int,
    kind: LabelKind,
    vm: TimeViewModel,
    onSelect: () -> Unit,
    onError: (String?) -> Unit,
) {
    var showPalette by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf(label.name) }

    val isMain = kind == LabelKind.Main
    val isSelected = if (isMain) {
        vm.selectedMain?.name == label.name
    } else {
        vm.selectedSub?.name == label.name && vm.selectedSub?.parent == label.parent
    }

    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Ui.parse(label.color))
                    .clickable { showPalette = !showPalette },
            )
            Spacer(Modifier.width(10.dp))

            if (editing) {
                AppTextField(editText, { editText = it }, Modifier.weight(1f))
                Text(
                    "✓",
                    Modifier
                        .clickable {
                            when (val result = vm.renameLabel(kind, index, editText)) {
                                is OpResult.Failure -> onError(result.message)
                                OpResult.Success -> {
                                    editing = false
                                    onError(null)
                                }
                            }
                        }
                        .padding(start = 8.dp),
                    color = Ui.Green,
                    fontSize = 18.sp,
                )
            } else {
                Text(
                    label.name,
                    Modifier
                        .weight(1f)
                        .clickable { onSelect() },
                    color = if (isSelected) Ui.Primary else Ui.TextHi,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                )
                Text(
                    "✎",
                    Modifier
                        .clickable {
                            editing = true
                            editText = label.name
                        }
                        .padding(start = 8.dp),
                    color = Ui.TextMid,
                    fontSize = 16.sp,
                )
            }

            Spacer(Modifier.width(8.dp))
            Text(
                "✕",
                Modifier.clickable { vm.deleteLabel(kind, index) },
                color = Ui.Red,
                fontSize = 16.sp,
            )
        }
        if (showPalette) {
            Spacer(Modifier.height(8.dp))
            PaletteGrid(label.color) { hex ->
                when (val result = vm.setLabelColor(kind, index, hex)) {
                    is OpResult.Failure -> onError(result.message)
                    OpResult.Success -> onError(null)
                }
            }
        }
    }
}
