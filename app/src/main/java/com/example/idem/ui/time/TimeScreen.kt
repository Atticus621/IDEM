package com.example.idem.ui.time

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.idem.core.Dates
import com.example.idem.data.model.TimeRecord
import com.example.idem.domain.ContinuedRecord
import com.example.idem.domain.DayRecordRow
import com.example.idem.domain.RecordQueries
import com.example.idem.domain.RecordSpan
import com.example.idem.domain.RingSegments
import com.example.idem.ui.Ui
import com.example.idem.ui.components.AppButton
import com.example.idem.ui.components.EmptyTip
import java.util.Calendar

@Composable
fun TimeScreen(vm: TimeViewModel) {
    val context = LocalContext.current
    val allRecords by vm.allRecords.collectAsState()
    val logs = remember(allRecords, vm.viewDateMillis) {
        RecordQueries.forDay(allRecords, vm.viewDateMillis)
    }
    // Durations are shown in whole minutes, so round "now" down for the list;
    // this keeps rows stable between minute ticks while the ring still ticks
    // every second.
    val now = vm.nowMillis
    val listNow = now - now % 60_000L
    val rows = remember(allRecords, vm.viewDateMillis, listNow) {
        RecordQueries.rowsForDay(allRecords, vm.viewDateMillis, listNow)
    }
    val recordCount = rows.count { it is DayRecordRow.Actual }
    val viewingToday = Dates.isSameDay(vm.viewDateMillis, now)
    val listState = rememberLazyListState()
    val scrollTarget = vm.scrollTargetRecordId

    // After adding a record, reveal it instead of leaving the list at the top.
    LaunchedEffect(scrollTarget, rows) {
        if (scrollTarget != null) {
            val index = rows.indexOfFirst {
                it is DayRecordRow.Actual && it.span.record.id == scrollTarget
            }
            if (index >= 0) listState.animateScrollToItem(index)
            vm.consumeScrollTarget()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Ui.Panel2)
                    .clickable { vm.prevDay() },
                contentAlignment = Alignment.Center,
            ) { Text("←", color = Ui.TextHi, fontSize = 18.sp) }

            Spacer(Modifier.width(10.dp))

            val dateStr = Dates.dateStr(vm.viewDateMillis)
            Text(
                dateStr,
                Modifier
                    .clip(RoundedCornerShape(13.dp))
                    .background(Ui.Panel2)
                    .clickable {
                        val c = Calendar.getInstance().apply { timeInMillis = vm.viewDateMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> vm.setViewDate(y, m, d) },
                            c.get(Calendar.YEAR),
                            c.get(Calendar.MONTH),
                            c.get(Calendar.DAY_OF_MONTH),
                        ).show()
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                color = Ui.TextHi,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )

            Spacer(Modifier.width(10.dp))

            AppButton(
                "Today",
                onClick = { vm.goToday() },
                container = Ui.PrimarySoft,
                textSize = 12,
            )

            Spacer(Modifier.width(10.dp))

            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Ui.Panel2)
                    .clickable { vm.nextDay() },
                contentAlignment = Alignment.Center,
            ) { Text("→", color = Ui.TextHi, fontSize = 18.sp) }
        }

        Spacer(Modifier.height(6.dp))

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ClockRing(
                records = allRecords,
                logs = logs,
                viewDateMillis = vm.viewDateMillis,
                nowMillis = vm.nowMillis,
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (viewingToday) "Today's Records" else "Records",
                color = Ui.TextHi,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(Ui.PrimarySoft)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text("$recordCount", color = Ui.Primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                .padding(14.dp),
        ) {
            if (rows.isEmpty()) {
                EmptyTip(
                    if (viewingToday) {
                        "No records yet today. Tap below to add one."
                    } else {
                        "No records for this day. Tap below to add one."
                    },
                )
            } else {
                LazyColumn(state = listState) {
                    // Oldest first: newly generated records appear at the bottom.
                    items(rows, key = { rowKey(it, vm.viewDateMillis) }) { row ->
                        when (row) {
                            is DayRecordRow.Actual -> LogItem(
                                span = row.span,
                                onEdit = { vm.openEditRecord(row.span.record.id) },
                                onDelete = { vm.deleteRecord(row.span.record.id) },
                            )
                            is DayRecordRow.Continued -> ContinuedLogItem(row.continuation)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        AppButton(
            "＋ Add Time Record",
            onClick = { vm.openAddRecord() },
            modifier = Modifier.fillMaxWidth(),
            bold = true,
        )
    }

    if (vm.dialog != null) RecordDialog(vm)
}

private fun rowKey(row: DayRecordRow, viewDateMillis: Long): String = when (row) {
    is DayRecordRow.Actual -> "rec-${row.span.record.id}"
    is DayRecordRow.Continued -> "cont-${row.continuation.record.id}-$viewDateMillis"
}

@Composable
private fun LogItem(span: RecordSpan, onEdit: () -> Unit, onDelete: () -> Unit) {
    val record = span.record
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(12.dp)
                .background(Ui.parse(record.mainColor), CircleShape),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(RecordQueries.label(record), color = Ui.TextHi, fontSize = 14.sp)
            Text(recordDetail(span), color = Ui.TextLow, fontSize = 12.sp)
        }
        Text(
            "✎",
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onEdit() }
                .padding(horizontal = 6.dp, vertical = 2.dp),
            color = Ui.Primary,
            fontSize = 16.sp,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            "✕",
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onDelete() }
                .padding(horizontal = 6.dp, vertical = 2.dp),
            color = Ui.Red,
            fontSize = 16.sp,
        )
    }
}

/** "07:00 · 3h · live", plus the end date when the next record is another day. */
private fun recordDetail(span: RecordSpan): String = buildString {
    append(Dates.hhmm(span.record.timestamp))
    append(" · ")
    append(Dates.durationText(span.durationMillis))
    if (span.ongoing) append(" · live")
    if (!Dates.isSameDay(span.record.timestamp, span.end)) {
        append(" → ")
        append(Dates.dateTimeMinute(span.end))
    }
}

/**
 * The previous activity carried over midnight, shown with "～". It is not a
 * stored record; tapping it is not offered because the origin is authoritative.
 */
@Composable
private fun ContinuedLogItem(cont: ContinuedRecord) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(12.dp)
                .background(Ui.parse(cont.record.mainColor).copy(alpha = 0.45f), CircleShape),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "～ ${RecordQueries.label(cont.record)}",
                color = Ui.TextMid,
                fontSize = 14.sp,
                fontStyle = FontStyle.Italic,
            )
            Text(continuedDetail(cont), color = Ui.TextLow, fontSize = 12.sp)
        }
    }
}

private fun continuedDetail(cont: ContinuedRecord): String = buildString {
    append("From ")
    append(Dates.dateTimeMinute(cont.originStart))
    append(" · Day ")
    append(cont.dayIndex)
    append(" · ")
    append(Dates.durationText(cont.durationMillis))
    if (cont.ongoing) append(" · live")
}

@Composable
private fun ClockRing(
    records: List<TimeRecord>,
    logs: List<TimeRecord>,
    viewDateMillis: Long,
    nowMillis: Long,
) {
    Box(Modifier.size(242.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = minDim * 0.4118f
            val innerR = minDim * 0.3588f
            val txtR = minDim * 0.3088f

            drawCircle(Color(0xFFE6EDF7), radius = outerR, center = Offset(cx, cy))

            val dayStart = Dates.startOfDay(viewDateMillis)
            val segments = RingSegments.build(records, viewDateMillis, nowMillis)
            segments.forEach { segment ->
                val startMin = (segment.start - dayStart) / 60000.0
                val endMin = (segment.end - dayStart) / 60000.0
                val startAngle = (startMin / (24.0 * 60.0) * 360.0 - 90.0).toFloat()
                val sweep = ((endMin - startMin) / (24.0 * 60.0) * 360.0).toFloat()
                if (sweep > 0f) {
                    val color = segment.colorHex
                        ?.let { Ui.parse(it).copy(alpha = SEGMENT_ALPHA) }
                        ?: DEFAULT_SEGMENT
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = Offset(cx - outerR, cy - outerR),
                        size = Size(outerR * 2, outerR * 2),
                    )
                }
            }

            val textPaint = android.graphics.Paint().apply {
                color = "#64748B".toColorInt()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                typeface = android.graphics.Typeface.create(
                    android.graphics.Typeface.DEFAULT,
                    android.graphics.Typeface.BOLD,
                )
                textSize = 11f * minDim / 340f
            }
            val fm = textPaint.fontMetrics
            val baselineOff = (fm.ascent + fm.descent) / 2f

            for (hour in 0..23) {
                val rad = Math.toRadians(hour / 24.0 * 360.0 - 90.0)
                val cos = Math.cos(rad).toFloat()
                val sin = Math.sin(rad).toFloat()
                drawLine(
                    Color(0xFFC9D6E8),
                    Offset(cx + outerR * cos, cy + outerR * sin),
                    Offset(cx + innerR * cos, cy + innerR * sin),
                    strokeWidth = 2f,
                )
                drawContext.canvas.nativeCanvas.drawText(
                    hour.toString(),
                    cx + txtR * cos,
                    cy + txtR * sin - baselineOff,
                    textPaint,
                )
            }

            logs.forEach { record ->
                val c = Calendar.getInstance().apply { timeInMillis = record.timestamp }
                val minute = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
                val rad = Math.toRadians(minute / (24.0 * 60.0) * 360.0 - 90.0)
                val cos = Math.cos(rad).toFloat()
                val sin = Math.sin(rad).toFloat()
                drawLine(
                    Ui.parse(record.mainColor),
                    Offset(cx + innerR * cos, cy + innerR * sin),
                    Offset(cx + (outerR + 3f) * cos, cy + (outerR + 3f) * sin),
                    strokeWidth = 3.5f,
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                centerTime(logs, viewDateMillis, nowMillis),
                color = Ui.Primary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(centerTip(records, viewDateMillis, nowMillis), color = Ui.TextMid, fontSize = 14.sp)
        }
    }
}

private fun centerTime(logs: List<TimeRecord>, viewDateMillis: Long, nowMillis: Long): String {
    val viewingToday = Dates.isSameDay(viewDateMillis, nowMillis)
    val dayEnd = Dates.startOfDay(viewDateMillis) + Dates.DAY_MS - 1
    val latest = logs.lastOrNull { it.timestamp <= (if (viewingToday) nowMillis else dayEnd) }
    val display = if (viewingToday) nowMillis else latest?.timestamp
    return display?.let { Dates.hhmm(it) } ?: "--:--"
}

private fun centerTip(records: List<TimeRecord>, viewDateMillis: Long, nowMillis: Long): String {
    if (Dates.isSameDay(viewDateMillis, nowMillis)) {
        val current = RecordQueries.currentActivity(records, nowMillis)
        return current?.let {
            "Now: ${RecordQueries.label(it.record)} · ${Dates.durationText(it.elapsedMillis)}"
        } ?: "No records yet"
    }
    val dayEnd = Dates.startOfDay(viewDateMillis) + Dates.DAY_MS - 1
    val latest = records.filter { it.timestamp <= dayEnd }.maxByOrNull { it.timestamp }
    return latest?.let { "Last: ${RecordQueries.label(it)}" } ?: "No records"
}

/** Translucent tint applied to label colours so the ring stays soft. */
private const val SEGMENT_ALPHA = 0.35f

/** Unmarked time uses a neutral grey instead of the old translucent blue. */
private val DEFAULT_SEGMENT = Color(0x3894A3B8)
