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
                            val cellEnd = cellStart + 3600000L
                            val cellEvents = state.calendarEvents.filter {
                                it.start < cellEnd && it.end > cellStart
                            }
                            CalendarCell(
                                width = dayW,
                                height = hourH,
                                cellStart = cellStart,
                                events = cellEvents,
                                onAdd = { state.openCalendarEventModal(cellStart) },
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
private fun CalendarCell(
    width: Dp,
    height: Dp,
    cellStart: Long,
    events: List<CalendarEvent>,
    onAdd: () -> Unit,
    onEdit: (CalendarEvent) -> Unit,
    onSelect: (List<CalendarEvent>) -> Unit
) {
    val cellEnd = cellStart + 3600000L
    Box(
        Modifier
            .width(width)
            .height(height)
            .background(Color.White)
            .drawBehind {
                // Draw the grid line behind the event chips so a multi-cell
                // event renders as one seamless block.
                val stroke = 0.5.dp.toPx()
                drawRect(
                    color = Color(0xFFEEF2F7),
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke)
                )
            }
            .clickable { onAdd() }
    ) {
        if (events.isNotEmpty()) {
            Box(Modifier.fillMaxSize().padding(horizontal = 1.dp)) {
                // Drawn in list order: later-imported events render on top.
                events.forEach { ev ->
                    val overlapStart = maxOf(ev.start, cellStart)
                    val overlapEnd = minOf(ev.end, cellEnd)
                    val topFrac = (overlapStart - cellStart).toFloat() / 3600000f
                    val durFrac = (overlapEnd - overlapStart).toFloat() / 3600000f
                    val topOff = height * topFrac
                    val chipH = (height * durFrac).coerceAtLeast(8.dp)
                    // Round only the outer corners so a multi-cell event reads
                    // as one continuous block with no seam at hour boundaries.
                    val roundTop = ev.start >= cellStart
                    val roundBottom = ev.end <= cellEnd
                    val r = 6.dp
                    val shape = RoundedCornerShape(
                        topStart = if (roundTop) r else 0.dp,
                        topEnd = if (roundTop) r else 0.dp,
                        bottomEnd = if (roundBottom) r else 0.dp,
                        bottomStart = if (roundBottom) r else 0.dp
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .offset(y = topOff)
                            .height(chipH)
                            .clip(shape)
                            .background(Ui.parse(ev.mainColor))
                            .clickable {
                                if (events.size > 1) onSelect(events) else onEdit(ev)
                            }
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    ) {
                        // Show the name once, in the event's top cell.
                        if (roundTop) {
                            Text(
                                ev.subName.ifEmpty { ev.mainName },
                                color = Color.White,
                                fontSize = 8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (events.size > 1) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Ui.Red)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            "${events.size}",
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
