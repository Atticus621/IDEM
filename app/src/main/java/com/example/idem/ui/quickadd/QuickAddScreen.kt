package com.example.idem.ui.quickadd

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.core.Dates
import com.example.idem.data.model.Label
import com.example.idem.ui.Ui
import com.example.idem.ui.components.AppButton

/**
 * Compact card shown by [QuickAddActivity] over the lock screen.
 * Pick a main label, optionally a sub-label, then Save records "now".
 */
@Composable
fun QuickAddScreen(
    vm: QuickAddViewModel,
    onClose: () -> Unit,
    onSaved: () -> Unit = {},
) {
    val context = LocalContext.current
    val mainLabels by vm.mainLabels.collectAsState()
    val subLabels by vm.subLabels.collectAsState()
    val selectedMain = vm.selectedMain
    val selectedSub = vm.selectedSub
    val subOptions = remember(subLabels, selectedMain) {
        subLabels.filter { it.parent == selectedMain?.name }
    }
    val nowLabel = remember { vm.nowLabel() }

    Box(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp)),
            shape = RoundedCornerShape(26.dp),
            color = Ui.Panel,
            border = BorderStroke(1.dp, Ui.Border),
            shadowElevation = 12.dp,
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Quick add", color = Ui.TextHi, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Record what you're doing now",
                            color = Ui.TextLow,
                            fontSize = 12.sp,
                        )
                    }
                    Text(
                        nowLabel,
                        color = Ui.Primary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(16.dp))

                if (mainLabels.isEmpty()) {
                    Text(
                        "No labels yet. Open IDEM to create one first.",
                        color = Ui.TextLow,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(16.dp))
                    AppButton(
                        "Close",
                        onClick = onClose,
                        container = Ui.Btn,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text("Main label", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    LabelChipRows(mainLabels, selectedMain?.name) { vm.selectMain(it) }

                    if (selectedMain != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Sub-label (optional)",
                            color = Ui.TextMid,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(6.dp))
                        if (subOptions.isEmpty()) {
                            Text(
                                "No sub-labels for this main label.",
                                color = Ui.TextLow,
                                fontSize = 12.sp,
                            )
                        } else {
                            LabelChipRows(subOptions, selectedSub?.name) { vm.selectSub(it) }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    val preview = if (selectedMain == null) {
                        "Choose a main label to continue."
                    } else {
                        val title = buildString {
                            append(selectedMain.name)
                            selectedSub?.let { append(" · ").append(it.name) }
                        }
                        "Will record $title at $nowLabel"
                    }
                    Text(preview, color = Ui.TextLow, fontSize = 12.sp)

                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppButton(
                            "Cancel",
                            onClick = onClose,
                            container = Ui.Btn,
                            modifier = Modifier.weight(1f),
                            textSize = 14,
                        )
                        AppButton(
                            "Save",
                            onClick = {
                                val record = vm.saveNow() ?: return@AppButton
                                val title = listOf(record.mainName, record.subName)
                                    .filter { it.isNotEmpty() }
                                    .joinToString(" · ")
                                Toast.makeText(
                                    context,
                                    "Saved $title at ${Dates.hhmm(record.timestamp)}",
                                    Toast.LENGTH_SHORT,
                                ).show()
                                // Refresh the ongoing notification immediately
                                // so it names the activity just started.
                                onSaved()
                                onClose()
                            },
                            container = Ui.Primary,
                            modifier = Modifier.weight(1f),
                            textSize = 14,
                            bold = true,
                            enabled = selectedMain != null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabelChipRows(
    labels: List<Label>,
    selectedName: String?,
    onPick: (Label) -> Unit,
) {
    labels.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { label ->
                LabelChip(
                    label = label,
                    selected = selectedName == label.name,
                    modifier = Modifier.weight(1f),
                    onClick = { onPick(label) },
                )
            }
            repeat(3 - row.size) {
                Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun LabelChip(
    label: Label,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Ui.PrimarySoft else Ui.Btn)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Ui.parse(label.color)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label.name,
            color = if (selected) Ui.Primary else Ui.TextMid,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
