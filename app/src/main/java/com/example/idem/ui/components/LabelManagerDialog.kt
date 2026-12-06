package com.example.idem.ui.components

import androidx.compose.foundation.background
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
import com.example.idem.data.repository.OpResult
import com.example.idem.ui.Ui

/**
 * Add / rename / recolor / delete one independent label set. Week categories
 * and habit labels share this dialog; the owner supplies the callbacks so the
 * repositories stay the only writers.
 */
@Composable
fun LabelManagerDialog(
    title: String,
    subtitle: String,
    labels: List<Label>,
    addPlaceholder: String,
    onAdd: (String, String) -> OpResult,
    onRename: (Int, String) -> OpResult,
    onColor: (Int, String) -> OpResult,
    onDelete: (Int) -> Unit,
    onClose: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var newColor by remember { mutableStateOf("#60a5fa") }
    var showNewPalette by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Modal(onDismiss = onClose) {
        Text(title, color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = Ui.TextLow, fontSize = 12.sp)
        if (error != null) {
            Spacer(Modifier.height(6.dp))
            Text(error!!, color = Ui.Red, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            labels.forEachIndexed { index, label ->
                key(label.name) {
                    LabelRow(
                        label = label,
                        index = index,
                        onRename = onRename,
                        onColor = onColor,
                        onDelete = onDelete,
                        onError = { error = it },
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AppTextField(newName, { newName = it }, Modifier.weight(1f), placeholder = addPlaceholder)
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
                        when (val result = onAdd(newName, newColor)) {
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
        AppButton(
            "Close",
            onClick = onClose,
            container = Ui.Btn,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LabelRow(
    label: Label,
    index: Int,
    onRename: (Int, String) -> OpResult,
    onColor: (Int, String) -> OpResult,
    onDelete: (Int) -> Unit,
    onError: (String?) -> Unit,
) {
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
                    .clickable { showPalette = !showPalette },
            )
            Spacer(Modifier.width(10.dp))

            if (editing) {
                AppTextField(editText, { editText = it }, Modifier.weight(1f))
                Text(
                    "✓",
                    Modifier
                        .clickable {
                            when (val result = onRename(index, editText)) {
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
                Text(label.name, Modifier.weight(1f), color = Ui.TextHi, fontSize = 14.sp)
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
                Modifier.clickable { onDelete(index) },
                color = Ui.Red,
                fontSize = 16.sp,
            )
        }
        if (showPalette) {
            Spacer(Modifier.height(8.dp))
            PaletteGrid(label.color) { hex ->
                when (val result = onColor(index, hex)) {
                    is OpResult.Failure -> onError(result.message)
                    OpResult.Success -> onError(null)
                }
            }
        }
    }
}
