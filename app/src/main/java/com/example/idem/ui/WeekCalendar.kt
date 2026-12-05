package com.example.idem.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.AppState
import com.example.idem.data.CalendarEvent
import com.example.idem.util.Dates
import java.util.Calendar

private val DAY_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private const val FIRST_HOUR = 7
private const val LAST_HOUR = 22
private const val HOUR_COUNT = LAST_HOUR - FIRST_HOUR + 1

@Composable
fun WeekCalendarPanel(state: AppState) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppButton("‹", onClick = { state.changeWeek(-1) }, container = Ui.Panel2, textSize = 16)
            Text(
                weekRangeText(state.calendarStartMillis) + "  ▾",
                Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Ui.Panel2)
                    .clickable {
                        val c = Calendar.getInstance().apply { timeInMillis = state.calendarStartMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> state.setCalendarWeekFromDate(y, m, d) },
                            c.get(Calendar.YEAR),
                            c.get(Calendar.MONTH),
                            c.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center,
                color = Ui.Primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            AppButton("Today", onClick = { state.goThisWeek() }, container = Ui.PrimarySoft, textSize = 12)
            Spacer(Modifier.width(6.dp))
            AppButton("›", onClick = { state.changeWeek(1) }, container = Ui.Panel2, textSize = 16)
        }

        Spacer(Modifier.height(10.dp))

        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, Ui.Border, RoundedCornerShape(20.dp))
                .background(Ui.Card)
        ) {
            // Fit all seven days in the available width, and scale hour rows so
            // the whole 07:00–23:00 range fits the available height. On very
            // small screens the (minimum-height) grid scrolls vertically.
            val timeColW = 36.dp
            val dayW = (maxWidth - timeColW) / 7
            val headerH = 32.dp
            val hourH = ((maxHeight - headerH) / HOUR_COUNT).coerceIn(18.dp, 64.dp)

            Column(Modifier.verticalScroll(rememberScrollState())) {
                val monday = Dates.startOfWeek(state.calendarStartMillis)
                // header
                Row(Modifier.height(headerH)) {
                    Box(
                        Modifier.width(timeColW).height(headerH).background(Ui.Panel2),
                        contentAlignment = Alignment.Center
                    ) { Text("Time", fontSize = 9.sp, color = Ui.TextMid) }

                    for (i in 0..6) {
                        val day = Dates.addDays(monday, i)
                        val isToday = Dates.isSameDay(day, System.currentTimeMillis())
                        Box(
                            Modifier.width(dayW).height(headerH).background(Ui.Panel2),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    DAY_NAMES[i],
                                    fontSize = 10.sp,
                                    color = if (isToday) Ui.Primary else Ui.TextMid,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    Dates.monthDay(day),
                                    fontSize = 9.sp,
                                    color = if (isToday) Ui.Primary else Ui.TextLow
                                )
                            }
                        }
                    }
                }

                Box(Modifier.fillMaxWidth().height(hourH * HOUR_COUNT)) {
                    // Base grid (time labels + clickable empty cells)
                    Column {
                        for (h in FIRST_HOUR..LAST_HOUR) {
                            Row(Modifier.height(hourH)) {
                                Box(
                                    Modifier.width(timeColW).height(hourH).background(Ui.Panel2),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${Dates.pad2(h)}:00",
                                        fontSize = 8.sp,
                                        color = Ui.TextMid,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                for (i in 0..6) {
                                    val day = Dates.addDays(monday, i)
                                    val cellStart = day + h * 3600000L
                                    GridCell(
                                        width = dayW,
                                        height = hourH,
                                        onClick = { state.openCalendarEventModal(cellStart) }
                                    )
                                }
                            }
                        }
                    }

                    // Event overlay: one continuous block per event, right of
                    // the time column, so long names can center & wrap freely.
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(hourH * HOUR_COUNT)
                            .padding(start = timeColW)
                    ) {
                        for (i in 0..6) {
                            val day = Dates.addDays(monday, i)
                            val gridTop = day + FIRST_HOUR * 3600000L
                            val gridBottom = day + (LAST_HOUR + 1) * 3600000L
                            val dayEvents = state.calendarEvents.filter {
                                it.start < gridBottom && it.end > gridTop
                            }
                            DayEventsColumn(
                                width = dayW,
                                height = hourH * HOUR_COUNT,
                                dayStart = day,
                                events = dayEvents,
                                onEdit = { ev -> state.openEditCalendarEvent(ev.id) },
                                onSelect = { evs -> state.openEventPicker(evs) }
                            )
                        }
                    }
                }
            }
        }

        Text(
            "Tap an empty cell to add an event; tap an event to edit it.",
            fontSize = 11.sp,
            color = Ui.TextLow,
            modifier = Modifier.padding(top = 8.dp, start = 2.dp)
        )
    }
}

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
                    style = Stroke(width = stroke)
                )
            }
            .clickable { onClick() }
    )
}

@Composable
private fun DayEventsColumn(
    width: Dp,
    height: Dp,
    dayStart: Long,
    events: List<CalendarEvent>,
    onEdit: (CalendarEvent) -> Unit,
    onSelect: (List<CalendarEvent>) -> Unit
) {
    val gridTop = dayStart + FIRST_HOUR * 3600000L
    val gridBottom = dayStart + (LAST_HOUR + 1) * 3600000L
    val gridMillis = HOUR_COUNT * 3600000L

    Box(Modifier.width(width).height(height)) {
        events.forEach { ev ->
            val top = maxOf(ev.start, gridTop)
            val bottom = minOf(ev.end, gridBottom)
            if (bottom <= top) return@forEach
            val y = height * ((top - gridTop).toFloat() / gridMillis.toFloat())
            val h = height * ((bottom - top).toFloat() / gridMillis.toFloat())

            val overlapping = events.filter { other ->
                other.id != ev.id && other.start < ev.end && other.end > ev.start
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .offset(y = y)
                    .height(h)
                    .padding(horizontal = 1.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Ui.parse(ev.mainColor))
                    .clickable {
                        if (overlapping.isNotEmpty()) onSelect(listOf(ev) + overlapping) else onEdit(ev)
                    }
                    .padding(horizontal = 3.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        ev.subName.ifEmpty { ev.mainName },
                        color = Color.White,
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 10,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (ev.location.isNotEmpty()) {
                        Text(
                            "@${ev.location}",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 7.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (overlapping.isNotEmpty()) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Ui.Red)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            "${overlapping.size + 1}",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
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
