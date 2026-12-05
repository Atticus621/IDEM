package com.example.idem.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.AppState
import com.example.idem.data.TimeRecord
import com.example.idem.util.Dates
import java.util.Calendar

@Composable
fun TimeRingPanel(state: AppState) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Ui.Panel2)
                    .clickable { state.prevDay() },
                contentAlignment = Alignment.Center
            ) { Text("←", color = Ui.TextHi, fontSize = 18.sp) }

            Spacer(Modifier.width(10.dp))

            val dateStr = Dates.dateStr(state.viewDateMillis)
            Text(
                dateStr,
                Modifier
                    .clip(RoundedCornerShape(13.dp))
                    .background(Ui.Panel2)
                    .clickable {
                        val c = Calendar.getInstance().apply { timeInMillis = state.viewDateMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> state.setViewDate(y, m, d) },
                            c.get(Calendar.YEAR),
                            c.get(Calendar.MONTH),
                            c.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                color = Ui.TextHi,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.width(10.dp))

            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Ui.Panel2)
                    .clickable { state.nextDay() },
                contentAlignment = Alignment.Center
            ) { Text("→", color = Ui.TextHi, fontSize = 18.sp) }
        }

        Spacer(Modifier.height(6.dp))

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ClockRing(state)
        }

        Spacer(Modifier.height(6.dp))

        val logs = state.todayLogs()
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Today's Records", color = Ui.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(Ui.PrimarySoft)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("${logs.size}", color = Ui.Primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Ui.Card)
                .border(1.dp, Ui.Border, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            if (logs.isEmpty()) {
                EmptyTip("No records yet today. Tap below to add one.")
            } else {
                LazyColumn {
                    items(logs.reversed(), key = { it.id }) { r ->
                        LogItem(
                            r = r,
                            onEdit = { state.openEditRecord(r.id) },
                            onDelete = {
                                state.askConfirm("Delete this record?") { state.deleteRecord(r.id) }
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        AppButton(
            "＋ Add Time Record",
            onClick = { state.openRecordModal() },
            modifier = Modifier.fillMaxWidth(),
            bold = true
        )
    }
}

@Composable
private fun LogItem(r: TimeRecord, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(12.dp)
                .background(Ui.parse(r.mainColor), CircleShape)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            val title = if (r.subName.isNotEmpty()) "${r.mainName} · ${r.subName}" else r.mainName
            Text(title, color = Ui.TextHi, fontSize = 14.sp)
            Text(Dates.hhmm(r.timestamp), color = Ui.TextLow, fontSize = 12.sp)
        }
        Text(
            "✎",
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onEdit() }
                .padding(horizontal = 6.dp, vertical = 2.dp),
            color = Ui.Primary,
            fontSize = 16.sp
        )
        Spacer(Modifier.width(4.dp))
        Text(
            "✕",
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onDelete() }
                .padding(horizontal = 6.dp, vertical = 2.dp),
            color = Ui.Red,
            fontSize = 16.sp
        )
    }
}

@Composable
private fun ClockRing(state: AppState) {
    Box(Modifier.size(242.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = minDim * 0.4118f
            val innerR = minDim * 0.3588f
            val txtR = minDim * 0.3088f

            drawCircle(Color(0xFFE6EDF7), radius = outerR, center = Offset(cx, cy))

            val dayStart = Dates.startOfDay(state.viewDateMillis)
            ringSegments(state, dayStart).forEach { seg ->
                val startMin = (seg.start - dayStart) / 60000.0
                val endMin = (seg.end - dayStart) / 60000.0
                val startAngle = (startMin / (24.0 * 60.0) * 360.0 - 90.0).toFloat()
                val sweep = ((endMin - startMin) / (24.0 * 60.0) * 360.0).toFloat()
                if (sweep > 0f) {
                    drawArc(
                        color = seg.color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = Offset(cx - outerR, cy - outerR),
                        size = Size(outerR * 2, outerR * 2)
                    )
                }
            }

            val textPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#64748B")
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                textSize = 11f * minDim / 340f
            }
            val fm = textPaint.fontMetrics
            val baselineOff = (fm.ascent + fm.descent) / 2f

            for (h in 0..23) {
                val rad = Math.toRadians(h / 24.0 * 360.0 - 90.0)
                val cos = Math.cos(rad).toFloat()
                val sin = Math.sin(rad).toFloat()
                val x1 = cx + outerR * cos
                val y1 = cy + outerR * sin
                val x2 = cx + innerR * cos
                val y2 = cy + innerR * sin
                drawLine(Color(0xFFC9D6E8), Offset(x1, y1), Offset(x2, y2), strokeWidth = 2f)

                val tx = cx + txtR * cos
                val ty = cy + txtR * sin
                drawContext.canvas.nativeCanvas.drawText(h.toString(), tx, ty - baselineOff, textPaint)
            }

            state.todayLogs().forEach { rec ->
                val c = Calendar.getInstance().apply { timeInMillis = rec.timestamp }
                val minute = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
                val rad = Math.toRadians(minute / (24.0 * 60.0) * 360.0 - 90.0)
                val cos = Math.cos(rad).toFloat()
                val sin = Math.sin(rad).toFloat()
                val x1 = cx + innerR * cos
                val y1 = cy + innerR * sin
                val x2 = cx + (outerR + 3f) * cos
                val y2 = cy + (outerR + 3f) * sin
                drawLine(Ui.parse(rec.mainColor), Offset(x1, y1), Offset(x2, y2), strokeWidth = 3.5f)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                centerTime(state),
                color = Ui.Primary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            Text(centerTip(state), color = Ui.TextMid, fontSize = 14.sp)
        }
    }
}

/** One coloured arc of the ring, covering [start] .. [end] (millis). */
private data class RingSegment(val start: Long, val end: Long, val color: Color)

/** Translucent tint applied to label colours so the ring stays soft. */
private const val SEGMENT_ALPHA = 0.35f

/**
 * Splits the viewed day (from midnight to now, or to end-of-day for past days)
 * into arcs, one per active label, so the ring is "covered" by the colour of
 * whatever was recorded most recently. Periods with no active label fall back
 * to the default translucent blue, and the last record's colour carries across
 * midnight into the next day (e.g. 23:45 Sleep stays grey until the 07:00
 * Phone record turns the remainder red).
 */
private fun ringSegments(state: AppState, dayStart: Long): List<RingSegment> {
    val dayEnd = dayStart + 24 * 60 * 60 * 1000L // exclusive end of day
    if (dayStart > state.nowMillis) return emptyList() // future day: nothing to cover yet
    val viewingToday = Dates.isSameDay(state.viewDateMillis, state.nowMillis)
    val end = if (viewingToday) state.nowMillis.coerceAtMost(dayEnd) else dayEnd

    val defaultColor = Color(0x382563EB)
    val prior = state.records.filter { it.timestamp < dayStart }.maxByOrNull { it.timestamp }
    val dayRecs = state.todayLogs()

    val times = mutableListOf<Long>()
    val colors = mutableListOf<Color>()
    if (prior != null) {
        times.add(dayStart)
        colors.add(Ui.parse(prior.mainColor).copy(alpha = SEGMENT_ALPHA))
    }
    dayRecs.forEach {
        times.add(it.timestamp)
        colors.add(Ui.parse(it.mainColor).copy(alpha = SEGMENT_ALPHA))
    }

    if (times.isEmpty()) return listOf(RingSegment(dayStart, end, defaultColor))

    val segs = mutableListOf<RingSegment>()
    if (times.first() > dayStart) segs.add(RingSegment(dayStart, times.first(), defaultColor))
    for (i in times.indices) {
        val start = times[i]
        val segEnd = if (i + 1 < times.size) times[i + 1] else end
        if (segEnd > start) segs.add(RingSegment(start, segEnd, colors[i]))
    }
    return segs
}

@Composable
private fun centerTime(state: AppState): String {
    val viewingToday = Dates.isSameDay(state.viewDateMillis, state.nowMillis)
    val endMs = Dates.startOfDay(state.viewDateMillis) + 24 * 60 * 60 * 1000L - 1
    val latest = state.todayLogs().filter { it.timestamp <= (if (viewingToday) state.nowMillis else endMs) }.lastOrNull()
    val display = if (viewingToday) state.nowMillis else latest?.timestamp
    return if (display != null) Dates.hhmm(display) else "--:--"
}

@Composable
private fun centerTip(state: AppState): String {
    val viewingToday = Dates.isSameDay(state.viewDateMillis, state.nowMillis)
    val endMs = Dates.startOfDay(state.viewDateMillis) + 24 * 60 * 60 * 1000L - 1
    val latest = state.todayLogs().filter { it.timestamp <= (if (viewingToday) state.nowMillis else endMs) }.lastOrNull()
    return when {
        latest != null -> "Latest: ${latest.mainName}${if (latest.subName.isNotEmpty()) " · ${latest.subName}" else ""}"
        viewingToday -> "No records yet"
        else -> "No records"
    }
}
