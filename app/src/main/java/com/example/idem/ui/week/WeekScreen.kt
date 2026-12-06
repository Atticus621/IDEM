package com.example.idem.ui.week

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.core.Dates
import com.example.idem.data.model.CalendarEvent
import com.example.idem.domain.MonthDayCell
import com.example.idem.domain.MonthGrid
import com.example.idem.domain.WeekEventBlock
import com.example.idem.domain.WeekLayout
import com.example.idem.ui.Ui
import com.example.idem.ui.components.AppButton
import java.util.Calendar

private val DAY_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
fun WeekScreen(vm: WeekViewModel) {
    val context = LocalContext.current
    val events by vm.allEvents.collectAsState()
    val isMonth = vm.viewMode == CalendarViewMode.Month

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppButton("‹", onClick = { vm.changePage(-1) }, container = Ui.Panel2, textSize = 16)
            Text(
                if (isMonth) Dates.monthLabel(vm.monthMillis) else weekRangeText(vm.weekStartMillis) + "  ▾",
                Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Ui.Panel2)
                    .clickable {
                        val anchor = if (isMonth) vm.monthMillis else vm.weekStartMillis
                        val c = Calendar.getInstance().apply { timeInMillis = anchor }
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> vm.setWeekFromDate(y, m, d) },
                            c.get(Calendar.YEAR),
                            c.get(Calendar.MONTH),
                            c.get(Calendar.DAY_OF_MONTH),
                        ).show()
                    }
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center,
                color = Ui.Primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            AppButton("Today", onClick = { vm.goThisWeek() }, container = Ui.PrimarySoft, textSize = 12)
            Spacer(Modifier.width(6.dp))
            AppButton("›", onClick = { vm.changePage(1) }, container = Ui.Panel2, textSize = 16)
        }

        Spacer(Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Ui.Panel2)
                    .padding(3.dp),
            ) {
                ViewModeChip("Week", !isMonth) { vm.switchMode(CalendarViewMode.Week) }
                ViewModeChip("Month", isMonth) { vm.switchMode(CalendarViewMode.Month) }
            }
            Spacer(Modifier.weight(1f))
            if (isMonth) HeatLegend()
        }

        Spacer(Modifier.height(8.dp))

        if (isMonth) {
            MonthView(events, vm.monthMillis, Modifier.weight(1f)) { day ->
                vm.openWeekForDay(day)
            }
        } else {
            WeekGridView(vm, events, Modifier.weight(1f))
        }

        Text(
            if (isMonth) {
                "Colour shows scheduled hours per day; tap a day to open its week."
            } else {
                "Tap an empty cell to add an event; tap an event to edit it."
            },
            fontSize = 11.sp,
            color = Ui.TextLow,
            modifier = Modifier.padding(top = 8.dp, start = 2.dp),
        )
    }

    if (vm.dialog != null) EventDialog(vm)
    vm.pickerEvents?.let { EventPickerDialog(vm, it) }
    if (vm.showCategoryManager) WeekCategoryDialog(vm)
}

@Composable
private fun ViewModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) Ui.Primary else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) Color.White else Ui.TextMid,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun HeatLegend() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Less", color = Ui.TextLow, fontSize = 9.sp)
        Spacer(Modifier.width(4.dp))
        for (step in 0..4) {
            Box(
                Modifier
                    .padding(horizontal = 1.dp)
                    .size(9.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(heatColor(step / 4f)),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text("More", color = Ui.TextLow, fontSize = 9.sp)
    }
}

@Composable
private fun WeekGridView(
    vm: WeekViewModel,
    events: List<CalendarEvent>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, Ui.Border, RoundedCornerShape(20.dp))
            .background(Ui.Card),
    ) {
        // Fit all seven days in the available width, and scale hour rows so
        // the whole 07:00–23:00 range fits the available height. On very
        // small screens the (minimum-height) grid scrolls vertically.
        val timeColW = 36.dp
        val dayW = (maxWidth - timeColW) / 7
        val headerH = 32.dp
        val hourH = ((maxHeight - headerH) / WeekLayout.HOUR_COUNT).coerceIn(18.dp, 64.dp)

        Column(Modifier.verticalScroll(rememberScrollState())) {
            val monday = Dates.startOfWeek(vm.weekStartMillis)
            Row(Modifier.height(headerH)) {
                Box(
                    Modifier.width(timeColW).height(headerH).background(Ui.Panel2),
                    contentAlignment = Alignment.Center,
                ) { Text("Time", fontSize = 9.sp, color = Ui.TextMid) }

                for (i in 0..6) {
                    val day = Dates.addDays(monday, i)
                    val isToday = Dates.isSameDay(day, System.currentTimeMillis())
                    Box(
                        Modifier.width(dayW).height(headerH).background(Ui.Panel2),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                DAY_NAMES[i],
                                fontSize = 10.sp,
                                color = if (isToday) Ui.Primary else Ui.TextMid,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            )
                            Text(
                                Dates.monthDay(day),
                                fontSize = 9.sp,
                                color = if (isToday) Ui.Primary else Ui.TextLow,
                            )
                        }
                    }
                }
            }

            Box(Modifier.fillMaxWidth().height(hourH * WeekLayout.HOUR_COUNT)) {
                // Base grid (time labels + clickable empty cells)
                Column {
                    for (h in WeekLayout.FIRST_HOUR..WeekLayout.LAST_HOUR) {
                        Row(Modifier.height(hourH)) {
                            Box(
                                Modifier.width(timeColW).height(hourH).background(Ui.Panel2),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${Dates.pad2(h)}:00",
                                    fontSize = 8.sp,
                                    color = Ui.TextMid,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            for (i in 0..6) {
                                val day = Dates.addDays(monday, i)
                                val cellStart = day + h * 3_600_000L
                                GridCell(
                                    width = dayW,
                                    height = hourH,
                                    onClick = { vm.openAddEvent(cellStart) },
                                )
                            }
                        }
                    }
                }

                // Event overlay: one continuous block per event.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(hourH * WeekLayout.HOUR_COUNT)
                        .padding(start = timeColW),
                ) {
                    for (i in 0..6) {
                        val day = Dates.addDays(monday, i)
                        DayEventsColumn(
                            width = dayW,
                            height = hourH * WeekLayout.HOUR_COUNT,
                            dayStart = day,
                            events = events,
                            onEdit = { ev -> vm.openEditEvent(ev.id) },
                            onSelect = { evs -> vm.openEventPicker(evs) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthView(
    events: List<CalendarEvent>,
    monthMillis: Long,
    modifier: Modifier = Modifier,
    onDayClick: (Long) -> Unit,
) {
    val cells = remember(events, monthMillis) { MonthGrid.build(events, monthMillis) }

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, Ui.Border, RoundedCornerShape(20.dp))
            .background(Ui.Card)
            .padding(8.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(22.dp)) {
            DAY_NAMES.forEach { name ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(name, fontSize = 9.sp, color = Ui.TextMid, fontWeight = FontWeight.Medium)
                }
            }
        }

        Column(Modifier.weight(1f)) {
            for (row in 0 until MonthGrid.ROWS) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0 until MonthGrid.COLUMNS) {
                        val cell = cells[row * MonthGrid.COLUMNS + col]
                        MonthCell(
                            cell = cell,
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(2.dp),
                            onClick = { onDayClick(cell.millis) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthCell(cell: MonthDayCell, modifier: Modifier, onClick: () -> Unit) {
    val isToday = Dates.isSameDay(cell.millis, System.currentTimeMillis())
    val fraction = if (cell.inMonth) MonthGrid.heatFraction(cell.scheduledMillis) else 0f
    val background = if (cell.inMonth) heatColor(fraction) else Color.Transparent
    val textColor = when {
        !cell.inMonth -> Ui.TextLow.copy(alpha = 0.45f)
        fraction > 0.7f -> Color.White
        else -> Ui.TextHi
    }

    Box(
        modifier
            .clip(RoundedCornerShape(9.dp))
            .background(background)
            .border(
                width = if (isToday) 1.6.dp else 0.5.dp,
                color = if (isToday) Ui.Primary else Ui.Border,
                shape = RoundedCornerShape(9.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Dates.dayOfMonth(cell.millis).toString(),
                    color = textColor,
                    fontSize = 10.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                )
                Spacer(Modifier.weight(1f))
                if (cell.inMonth && cell.eventCount > 0) {
                    Text(
                        "${cell.eventCount}",
                        color = textColor.copy(alpha = 0.8f),
                        fontSize = 8.sp,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (cell.inMonth && cell.scheduledMillis > 0) {
                Text(
                    Dates.durationText(cell.scheduledMillis),
                    color = textColor.copy(alpha = 0.85f),
                    fontSize = 8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Empty day -> very light slate; 12h+ scheduled -> the app's red. */
private fun heatColor(fraction: Float): Color =
    if (fraction <= 0f) Color(0xFFF8FAFC) else lerp(Ui.RedSoft, Ui.Red, fraction)

@Composable
private fun GridCell(width: Dp, height: Dp, onClick: () -> Unit) {
    Box(
        Modifier
            .width(width)
            .height(height)
            .background(Color.White)
            .drawBehind {
                val stroke = 0.5.dp.toPx()
                drawRect(
                    color = Color(0xFFEEF2F7),
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke),
                )
            }
            .clickable { onClick() },
    )
}

@Composable
private fun DayEventsColumn(
    width: Dp,
    height: Dp,
    dayStart: Long,
    events: List<CalendarEvent>,
    onEdit: (CalendarEvent) -> Unit,
    onSelect: (List<CalendarEvent>) -> Unit,
) {
    val blocks = remember(events, dayStart) { WeekLayout.build(events, dayStart) }

    Box(Modifier.width(width).height(height)) {
        blocks.forEach { block ->
            EventBlockView(
                block = block,
                height = height,
                onEdit = onEdit,
                onSelect = onSelect,
            )
        }
    }
}

@Composable
private fun EventBlockView(
    block: WeekEventBlock,
    height: Dp,
    onEdit: (CalendarEvent) -> Unit,
    onSelect: (List<CalendarEvent>) -> Unit,
) {
    val event = block.event
    Box(
        Modifier
            .fillMaxWidth()
            .offset(y = height * block.topFraction)
            .height(height * block.heightFraction)
            .padding(horizontal = 1.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Ui.parse(event.categoryColor))
            .clickable {
                if (block.overlapping.isNotEmpty()) {
                    onSelect(listOf(event) + block.overlapping)
                } else {
                    onEdit(event)
                }
            }
            .padding(horizontal = 3.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                event.title.ifEmpty { event.categoryName },
                color = Color.White,
                fontSize = 9.sp,
                textAlign = TextAlign.Center,
                maxLines = 10,
                overflow = TextOverflow.Ellipsis,
            )
            if (event.location.isNotEmpty()) {
                Text(
                    "@${event.location}",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 7.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (block.overlapping.isNotEmpty()) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Ui.Red)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(
                    "${block.overlapping.size + 1}",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private fun weekRangeText(startMillis: Long): String {
    val monday = Dates.startOfWeek(startMillis)
    val sunday = Dates.addDays(monday, 6)
    val y = Calendar.getInstance().apply { timeInMillis = monday }.get(Calendar.YEAR)
    return "$y · ${Dates.monthDay(monday)} – ${Dates.monthDay(sunday)}"
}
