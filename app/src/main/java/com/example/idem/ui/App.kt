package com.example.idem.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.AppState
import kotlinx.coroutines.delay

@Composable
fun App(state: AppState) {
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            state.nowMillis = System.currentTimeMillis()
        }
    }

    Box(Modifier.fillMaxSize().background(Ui.Bg).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp)) {
            Box(Modifier.fillMaxWidth()) {
                Text("🕒 24 小时时间块", color = Color.White, fontSize = 24.sp)
                Text(
                    "⚙",
                    Modifier.align(Alignment.CenterEnd).clickable { state.showSettings = true },
                    color = Color.White,
                    fontSize = 28.sp
                )
            }
            Spacer(Modifier.height(18.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Ui.Panel2)
            ) {
                listOf("时间环", "周日历", "行为追踪").forEachIndexed { idx, label ->
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (state.selectedTab == idx) Ui.Primary else Color.Transparent)
                            .clickable { state.selectedTab = idx }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = Color.White, fontSize = 15.sp)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))

            when (state.selectedTab) {
                0 -> TimeRingPanel(state)
                1 -> WeekCalendarPanel(state)
                2 -> BehaviorPanel(state)
            }
        }
    }

    val confirmMsg = state.confirmMessage
    if (confirmMsg != null) {
        AlertDialog(
            onDismissRequest = {
                state.confirmMessage = null
                state.confirmAction = null
            },
            containerColor = Ui.Panel,
            titleContentColor = Color.White,
            textContentColor = Ui.TextMid,
            title = { Text("确认") },
            text = { Text(confirmMsg) },
            confirmButton = {
                TextButton(onClick = {
                    val a = state.confirmAction
                    state.confirmMessage = null
                    state.confirmAction = null
                    a?.invoke()
                }) { Text("确定", color = Ui.Primary) }
            },
            dismissButton = {
                TextButton(onClick = {
                    state.confirmMessage = null
                    state.confirmAction = null
                }) { Text("取消", color = Ui.TextLow) }
            }
        )
    }

    val alertMsg = state.alertMessage
    if (alertMsg != null) {
        AlertDialog(
            onDismissRequest = { state.alertMessage = null },
            containerColor = Ui.Panel,
            titleContentColor = Color.White,
            textContentColor = Ui.TextMid,
            title = { Text("提示") },
            text = { Text(alertMsg) },
            confirmButton = {
                TextButton(onClick = { state.alertMessage = null }) { Text("好的", color = Ui.Primary) }
            }
        )
    }

    if (state.showSettings) SettingsDialog(state)
    if (state.showRecordModal) RecordDialog(state)
    if (state.showLabelPicker) LabelPickerDialog(state)
}
