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
                    .clip(RoundedCornerShape(12.dp))
                    .background(Ui.Panel2)
                    .clickable { state.prevDay() },
                contentAlignment = Alignment.Center
            ) { Text("←", color = Color.White, fontSize = 18.sp) }

            Spacer(Modifier.width(10.dp))

            val dateStr = Dates.dateStr(state.viewDateMillis)
            Text(
                dateStr,
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1F2937))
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
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                color = Color.White,
                fontSize = 14.sp
            )

            Spacer(Modifier.width(10.dp))

            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Ui.Panel2)
                    .clickable { state.nextDay() },
                contentAlignment = Alignment.Center
            ) { Text("→", color = Color.White, fontSize = 18.sp) }
        }

        Spacer(Modifier.height(8.dp))

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ClockRing(state)
        }

        Spacer(Modifier.height(8.dp))

        Text("📋 本日记录", color = Color.White, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Ui.Border)
                .padding(14.dp)
        ) {
            val logs = state.todayLogs()
            if (logs.isEmpty()) {
                EmptyTip("本日暂无记录")
            } else {
                LazyColumn {
                    items(logs.reversed(), key = { it.id }) { r ->
                        LogItem(r) {
                            state.askConfirm("确定删除这条记录？") { state.deleteRecord(r.id) }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        AppButton("📌 添加时间记录", onClick = { state.openRecordModal() }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LogItem(r: TimeRecord, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(14.dp)
                .background(Ui.parse(r.mainColor), CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            val title = if (r.subName.isNotEmpty()) "${r.mainName} · ${r.subName}" else r.mainName
            Text(title, color = Color.White, fontSize = 14.sp)
            Text(Dates.hhmm(r.timestamp), color = Ui.TextLow, fontSize = 13.sp)
        }
        Text("✕", Modifier.clickable { onDelete() }, color = Color(0xFFF87171), fontSize = 16.sp)
    }
}

@Composable
private fun ClockRing(state: AppState) {
    Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = minDim * 0.4118f
            val innerR = minDim * 0.3588f
            val txtR = minDim * 0.3088f

            drawCircle(Color(0xFF334155), radius = outerR, center = Offset(cx, cy))

            val viewingToday = Dates.isSameDay(state.viewDateMillis, state.nowMillis)
            if (viewingToday) {
                val c = Calendar.getInstance().apply { timeInMillis = state.nowMillis }
                val totalMin = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
                val sweep = totalMin / (24f * 60f) * 360f
                drawArc(
                    color = Color(0xB82563EB),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = Offset(cx - outerR, cy - outerR),
                    size = Size(outerR * 2, outerR * 2)
                )
            }

            val textPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#f1f5f9")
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
                drawLine(Color(0xFFE2E8F0), Offset(x1, y1), Offset(x2, y2), strokeWidth = 2f)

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
                drawLine(Ui.parse(rec.mainColor), Offset(x1, y1), Offset(x2, y2), strokeWidth = 3f)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                centerTime(state),
                color = Ui.Cyan,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            Text(centerTip(state), color = Ui.TextMid, fontSize = 16.sp)
        }
    }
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
        latest != null -> "最近：${latest.mainName}${if (latest.subName.isNotEmpty()) " · ${latest.subName}" else ""}"
        viewingToday -> "等待记录"
        else -> "当日暂无记录"
    }
}
