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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.idem.di.AppContainer
import com.example.idem.di.AppViewModelFactory
import com.example.idem.ui.components.FeedbackHost
import com.example.idem.ui.habits.HabitsScreen
import com.example.idem.ui.habits.HabitsViewModel
import com.example.idem.ui.settings.SettingsScreen
import com.example.idem.ui.settings.SettingsViewModel
import com.example.idem.ui.time.TimeScreen
import com.example.idem.ui.time.TimeViewModel
import com.example.idem.ui.usage.UsageScreen
import com.example.idem.ui.usage.UsageViewModel
import com.example.idem.ui.week.WeekScreen
import com.example.idem.ui.week.WeekViewModel

private enum class AppTab(val icon: String, val label: String, val subtitle: String) {
    Time("🕒", "Time", "Your day at a glance"),
    Week("📅", "Calendar", "Plan your days and months"),
    Habits("🎯", "Habits", "Build better habits"),
    Apps("📱", "Apps", "Screen time & app usage"),
    Settings("⚙", "Settings", "Settings"),
}

@Composable
fun AppRoot(container: AppContainer) {
    val factory = remember(container) { AppViewModelFactory(container) }
    val timeViewModel: TimeViewModel = viewModel(factory = factory)
    val weekViewModel: WeekViewModel = viewModel(factory = factory)
    val habitsViewModel: HabitsViewModel = viewModel(factory = factory)
    val usageViewModel: UsageViewModel = viewModel(factory = factory)
    val settingsViewModel: SettingsViewModel = viewModel(factory = factory)

    var tab by rememberSaveable { mutableStateOf(AppTab.Time) }

    Box(Modifier.fillMaxSize().background(Ui.Bg).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(tab)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
            ) {
                when (tab) {
                    AppTab.Time -> TimeScreen(timeViewModel)
                    AppTab.Week -> WeekScreen(weekViewModel)
                    AppTab.Habits -> HabitsScreen(habitsViewModel)
                    AppTab.Apps -> UsageScreen(usageViewModel)
                    AppTab.Settings -> SettingsScreen(settingsViewModel)
                }
            }
            BottomBar(tab) { tab = it }
        }
    }

    FeedbackHost(container.feedback)
}

@Composable
private fun AppHeader(tab: AppTab) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Ui.Primary),
            contentAlignment = Alignment.Center,
        ) {
            Text("24", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("IDEM", color = Ui.TextHi, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(tab.subtitle, color = Ui.TextLow, fontSize = 12.sp)
        }
    }
}

@Composable
private fun BottomBar(selected: AppTab, onSelect: (AppTab) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
        shape = RoundedCornerShape(26.dp),
        color = Ui.Card,
        border = BorderStroke(1.dp, Ui.Border),
        shadowElevation = 10.dp,
    ) {
        Row(Modifier.padding(6.dp)) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selected
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) Ui.PrimarySoft else Color.Transparent)
                        .clickable { onSelect(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(tab.icon, fontSize = 18.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        tab.label,
                        color = if (isSelected) Ui.Primary else Ui.TextMid,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
