package com.example.idem.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.AppState
import com.example.idem.data.CalendarEvent
import com.example.idem.util.Dates
import java.util.Calendar

private val DAY_NAMES = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

@Composable
fun WeekCalendarPanel(state: AppState) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppButton("‹ 上周", onClick = { state.changeWeek(-1) }, container = Ui.Panel2, textSize = 13)
            Text(
                weekRangeText(state.calendarStartMillis),
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                color = Ui.TextMid,
                fontSize = 13.sp
            )
            AppButton("本周", onClick = { state.goThisWeek() }, container = Ui.Panel2, textSize = 13)
            AppButton("下周 ›", onClick = { state.changeWeek(1) }, container = Ui.Panel2, textSize = 13)
        }

        Spacer(Modifier.height(12.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFF475569))
                .background(Color(0xFFF8FAFC))
        ) {
            val hScroll = rememberScrollState()
            val vScroll = rememberScrollState()
            Column(
                Modifier
                    .horizontalScroll(hScroll)
                    .verticalScroll(vScroll)
            ) {
                val monday = Dates.startOfWeek(state.calendarStartMillis)
                // header
                Row {
                    Box(
                        Modifier
                            .width(58.dp)
                            .height(40.dp)
                            .background(Color(0xFFF8FAFC)),
                        contentAlignment = Alignment.Center
                    ) { Text("时间", fontSize = 12.sp, color = Color(0xFF334155)) }

                    for (i in 0..6) {
                        val day = Dates.addDays(monday, i)
                        val isToday = Dates.isSameDay(day, System.currentTimeMillis())
                        Box(
                            Modifier
                                .width(88.dp)
                                .height(40.dp)
                                .background(Color(0xFFF8FAFC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    DAY_NAMES[i],
                                    fontSize = 12.sp,
                                    color = if (isToday) Color(0xFF0284C7) else Color(0xFF334155),
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    Dates.monthDay(day),
                                    fontSize = 12.sp,
                                    color = if (isToday) Color(0xFF0284C7) else Color(0xFF334155)
                                )
                            }
                        }
                    }
                }

                for (h in 7..22) {
                    Row {
                        Box(
                            Modifier
                                .width(58.dp)
                                .height(64.dp)
                                .background(Color(0xFFF8FAFC)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${Dates.pad2(h)}:00", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                                Text("${h + 1}:00", fontSize = 12.sp, color = Color(0xFF475569))
                            }
                        }
                        for (i in 0..6) {
                            val day = Dates.addDays(monday, i)
                            val cellStart = day + h * 3600000L
                            val cellEvents = state.calendarEvents.filter { it.start >= cellStart && it.start < cellStart + 3600000L }
                            CalendarCell(
                                cellStart = cellStart,
                                events = cellEvents,
                                onAdd = { state.openCalendarEventModal(cellStart) },
                                onDelete = { ev ->
                                    state.askConfirm("「${ev.mainName}」\n确定删除此日历事件吗？") {
                                        state.deleteCalendarEvent(ev.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        Text(
            "点击空白时间格即可添加事件；点击已有事件可删除。默认事件时长 50 分钟，可在添加时调整。",
            fontSize = 11.sp,
            color = Ui.TextLow,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun CalendarCell(
    cellStart: Long,
    events: List<CalendarEvent>,
    onAdd: () -> Unit,
    onDelete: (CalendarEvent) -> Unit
) {
    Box(
        Modifier
            .width(88.dp)
            .height(64.dp)
            .background(Color.White)
            .border(0.5.dp, Color(0xFFE5E7EB))
            .clickable { onAdd() }
    ) {
        Column(Modifier.fillMaxSize().padding(2.dp)) {
            events.forEach { ev ->
                val mins = (ev.end - ev.start) / 60000L
                val height = maxOf(24.dp, (mins / 60f * 64f - 6f).dp)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(height)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Ui.parse(ev.mainColor))
                        .clickable { onDelete(ev) }
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                ) {
                    Column {
                        Text(
                            ev.mainName,
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ev.subName.isNotEmpty()) {
                            Text(
                                ev.subName,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            "${Dates.hhmm(ev.start)}–${Dates.hhmm(ev.end)}",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
    return "${y}年 ${Dates.monthDay(monday)} – ${Dates.monthDay(sunday)}"
}
