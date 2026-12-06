package com.example.idem.ui.usage

import android.app.DatePickerDialog
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.idem.core.Dates
import com.example.idem.data.model.AppUsage
import com.example.idem.data.model.UsageDay
import com.example.idem.ui.Ui
import com.example.idem.ui.components.AppButton
import com.example.idem.ui.components.EmptyTip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

@Composable
fun UsageScreen(vm: UsageViewModel) {
    val days by vm.days.collectAsState()
    val viewDay = vm.viewDateMillis
    val dateStr = Dates.dateStr(viewDay)
    val day = remember(days, dateStr) { days.firstOrNull { it.date == dateStr } }
    val isToday = Dates.isSameDay(viewDay, System.currentTimeMillis())

    val accessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { vm.onAccessResult() }

    LaunchedEffect(Unit) { vm.refreshRecent() }
    LaunchedEffect(viewDay) { vm.ensureDayLoaded() }

    fun openUsageSettings() {
        runCatching {
            accessLauncher.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }.onFailure {
            vm.notify("Could not open the usage-access settings on this device.")
        }
    }

    Column(Modifier.fillMaxSize()) {
        UsageDayNavigator(
            viewDay = viewDay,
            isToday = isToday,
            onPrev = vm::prevDay,
            onNext = vm::nextDay,
            onToday = vm::goToday,
            onPick = vm::setViewDate,
        )
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!vm.hasAccess) {
                item { UsageAccessCard(onOpenSettings = { openUsageSettings() }) }
            } else {
                item {
                    ScreenTimeCard(
                        day = day,
                        dateStr = dateStr,
                        refreshing = vm.refreshing,
                        onRefresh = vm::refreshRecent,
                    )
                }
                item { HourlyChartCard(day) }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Apps", color = Ui.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(Ui.PrimarySoft)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                "${day?.apps?.size ?: 0}",
                                color = Ui.Primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                val apps = day?.apps.orEmpty()
                if (apps.isEmpty()) {
                    item { AppsEmptyCard() }
                } else {
                    items(apps, key = { it.packageName }) { app ->
                        AppUsageRow(app = app, totalMillis = day?.totalMillis ?: 0L)
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageDayNavigator(
    viewDay: Long,
    isToday: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onPick: (Int, Int, Int) -> Unit,
) {
    val context = LocalContext.current
    val dateStr = Dates.dateStr(viewDay)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Ui.Panel2)
                .clickable { onPrev() },
            contentAlignment = Alignment.Center,
        ) { Text("←", color = Ui.TextHi, fontSize = 17.sp) }

        Spacer(Modifier.width(8.dp))

        Text(
            if (isToday) "$dateStr · Today" else dateStr,
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Ui.Panel2)
                .clickable {
                    val c = Calendar.getInstance().apply { timeInMillis = viewDay }
                    DatePickerDialog(
                        context,
                        { _, y, m, d -> onPick(y, m, d) },
                        c.get(Calendar.YEAR),
                        c.get(Calendar.MONTH),
                        c.get(Calendar.DAY_OF_MONTH),
                    ).show()
                }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            color = Ui.TextHi,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )

        Spacer(Modifier.width(8.dp))

        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Ui.Panel2)
                .clickable { onNext() },
            contentAlignment = Alignment.Center,
        ) { Text("→", color = Ui.TextHi, fontSize = 17.sp) }

        Spacer(Modifier.width(8.dp))

        AppButton("Today", onClick = onToday, container = Ui.PrimarySoft, textSize = 12)
    }
}

@Composable
private fun UsageAccessCard(onOpenSettings: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Ui.Card)
            .border(1.dp, Ui.Border, RoundedCornerShape(20.dp))
            .padding(18.dp),
    ) {
        Text(
            "See where your screen time goes",
            color = Ui.TextHi,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "IDEM reads Android's on-device usage statistics to show your daily screen " +
                "time, the 24-hour distribution and time per app. Everything stays on " +
                "this device.",
            color = Ui.TextLow,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(14.dp))
        AppButton(
            "Open usage access settings",
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth(),
            bold = true,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Choose IDEM in the list and enable usage access. Come back here when you're done.",
            color = Ui.TextLow,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun ScreenTimeCard(
    day: UsageDay?,
    dateStr: String,
    refreshing: Boolean,
    onRefresh: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Ui.Card)
            .border(1.dp, Ui.Border, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Screen time", color = Ui.TextLow, fontSize = 12.sp)
            Text(
                if (day == null) "—" else Dates.durationText(day.totalMillis),
                color = Ui.Primary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (day == null) {
                    "No usage data for this day"
                } else {
                    "$dateStr · ${day.apps.size} apps"
                },
                color = Ui.TextLow,
                fontSize = 11.sp,
            )
        }
        AppButton(
            if (refreshing) "…" else "Refresh",
            onClick = onRefresh,
            container = Ui.PrimarySoft,
            textSize = 11,
            enabled = !refreshing,
        )
    }
}

@Composable
private fun HourlyChartCard(day: UsageDay?) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Ui.Card)
            .border(1.dp, Ui.Border, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Text(
            "24-hour distribution",
            color = Ui.TextHi,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(3.dp))
        Text(peakSummary(day), color = Ui.TextLow, fontSize = 11.sp)
        Spacer(Modifier.height(12.dp))

        if (day == null || day.totalMillis == 0L) {
            Box(
                Modifier.fillMaxWidth().height(96.dp),
                contentAlignment = Alignment.Center,
            ) { EmptyTip("No usage recorded for this day.") }
        } else {
            HourlyBars(day.hourlyMillis)
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("00", "06", "12", "18", "24").forEach {
                    Text(it, color = Ui.TextLow, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun HourlyBars(values: List<Long>) {
    val barColor = Ui.Primary.copy(alpha = 0.85f)
    Canvas(Modifier.fillMaxWidth().height(110.dp)) {
        val baseline = size.height - 1.dp.toPx()
        val gap = 2.dp.toPx()
        val barWidth = ((size.width - gap * 23) / 24f).coerceAtLeast(1f)
        val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
        val maxBarHeight = baseline - 4.dp.toPx()

        drawLine(
            color = Ui.Border,
            start = Offset(0f, baseline),
            end = Offset(size.width, baseline),
            strokeWidth = 1.dp.toPx(),
        )

        values.forEachIndexed { index, value ->
            if (value <= 0L) return@forEachIndexed
            val h = (value.toFloat() / max) * maxBarHeight
            val x = index * (barWidth + gap)
            val radius = minOf(4.dp.toPx(), h / 2f, barWidth / 2f)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, baseline - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(radius),
            )
        }
    }
}

private fun peakSummary(day: UsageDay?): String {
    if (day == null || day.totalMillis == 0L) return "No usage recorded"
    val peak = day.hourlyMillis.maxOrNull() ?: 0L
    if (peak <= 0L) return "No usage recorded"
    val hour = day.hourlyMillis.indexOf(peak)
    val endHour = if (hour == 23) 24 else hour + 1
    return "Peak ${Dates.pad2(hour)}:00–${Dates.pad2(endHour)}:00 · ${Dates.durationText(peak)}"
}

@Composable
private fun AppsEmptyCard() {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Ui.Card)
            .border(1.dp, Ui.Border, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 18.dp),
    ) {
        EmptyTip("No app usage recorded for this day.")
    }
}

@Composable
private fun AppUsageRow(app: AppUsage, totalMillis: Long) {
    val fraction = if (totalMillis > 0L) {
        (app.durationMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Ui.Card)
            .border(1.dp, Ui.Border, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.packageName, 34.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    app.label.ifEmpty { app.packageName },
                    modifier = Modifier.weight(1f),
                    color = Ui.TextHi,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    Dates.durationText(app.durationMillis),
                    color = Ui.Primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Ui.Btn),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Ui.Primary.copy(alpha = 0.72f)),
                )
            }
            if (app.label.isNotEmpty() && app.label != app.packageName) {
                Spacer(Modifier.height(3.dp))
                Text(
                    app.packageName,
                    color = Ui.TextLow,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AppIcon(packageName: String, size: Dp) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                // Downscale once: a list of 50+ apps should not keep full-size
                // launcher bitmaps in memory.
                context.packageManager.getApplicationIcon(packageName)
                    .toBitmap(128, 128)
                    .asImageBitmap()
            }.getOrNull()
        }
    }
    val shape = RoundedCornerShape(size * 0.25f)
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = null,
            modifier = Modifier.size(size).clip(shape),
            contentScale = ContentScale.Fit,
        )
    } else {
        Box(
            Modifier.size(size).clip(shape).background(Ui.PrimarySoft),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                packageName.take(1).uppercase(),
                color = Ui.Primary,
                fontSize = (size.value / 2.6f).sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
