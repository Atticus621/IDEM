package com.example.idem.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.AppState
import kotlinx.coroutines.delay

private const val TAB_TIME = 0
private const val TAB_WEEK = 1
private const val TAB_HABITS = 2

@Composable
fun App(state: AppState) {
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            state.nowMillis = System.currentTimeMillis()
        }
    }

    Box(Modifier.fillMaxSize().background(Ui.Bg).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(state)

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                when (state.selectedTab) {
                    TAB_TIME -> TimeRingPanel(state)
                    TAB_WEEK -> WeekCalendarPanel(state)
                    else -> BehaviorPanel(state)
                }
            }

            BottomBar(state)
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
            titleContentColor = Ui.TextHi,
            textContentColor = Ui.TextMid,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Confirm") },
            text = { Text(confirmMsg) },
            confirmButton = {
                TextButton(onClick = {
                    val a = state.confirmAction
                    state.confirmMessage = null
                    state.confirmAction = null
                    a?.invoke()
                }) { Text("OK", color = Ui.Primary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    state.confirmMessage = null
                    state.confirmAction = null
                }) { Text("Cancel", color = Ui.TextLow) }
            }
        )
    }

    val alertMsg = state.alertMessage
    if (alertMsg != null) {
        AlertDialog(
            onDismissRequest = { state.alertMessage = null },
            containerColor = Ui.Panel,
            titleContentColor = Ui.TextHi,
            textContentColor = Ui.TextMid,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Notice") },
            text = { Text(alertMsg) },
            confirmButton = {
                TextButton(onClick = { state.alertMessage = null }) {
                    Text("OK", color = Ui.Primary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (state.showSettings) SettingsDialog(state)
    if (state.showRecordModal) RecordDialog(state)
    if (state.showCalendarEventModal) CalendarEventDialog(state)
    if (state.showEventPicker) EventPickerDialog(state)
    if (state.showLabelPicker) LabelPickerDialog(state)
}

@Composable
private fun AppHeader(state: AppState) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Ui.Primary),
            contentAlignment = Alignment.Center
        ) {
            Text("24", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("IDEM", color = Ui.TextHi, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                when (state.selectedTab) {
                    TAB_TIME -> "Your day at a glance"
                    TAB_WEEK -> "Plan your week"
                    else -> "Build better habits"
                },
                color = Ui.TextLow,
                fontSize = 12.sp
            )
        }
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Ui.Panel2)
                .clickable { state.showSettings = true },
            contentAlignment = Alignment.Center
        ) {
            Text("⚙", color = Ui.Primary, fontSize = 19.sp)
        }
    }
}

@Composable
private fun BottomBar(state: AppState) {
    val items = listOf("🕒" to "Time", "📅" to "Week", "🎯" to "Habits")
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
        shape = RoundedCornerShape(26.dp),
        color = Ui.Card,
        border = BorderStroke(1.dp, Ui.Border),
        shadowElevation = 10.dp
    ) {
        Row(Modifier.padding(6.dp)) {
            items.forEachIndexed { idx, (icon, label) ->
                val selected = state.selectedTab == idx
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) Ui.PrimarySoft else Color.Transparent)
                        .clickable { state.selectedTab = idx }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(icon, fontSize = 18.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        label,
                        color = if (selected) Ui.Primary else Ui.TextMid,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}
