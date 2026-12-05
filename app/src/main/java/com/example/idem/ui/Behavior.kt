package com.example.idem.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.AppState
import com.example.idem.data.DailyTask
import com.example.idem.data.NegativeBehavior
import com.example.idem.data.PositiveTask
import com.example.idem.util.Dates
import java.util.Calendar

@Composable
fun BehaviorPanel(state: AppState) {
    var subTab by remember { mutableStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Ui.Panel2)
                .padding(4.dp)
        ) {
            SubTab("Daily", 0, subTab) { subTab = it }
            SubTab("Positive", 1, subTab) { subTab = it }
            SubTab("Negative", 2, subTab) { subTab = it }
        }
        Spacer(Modifier.height(14.dp))

        when (subTab) {
            0 -> DailyPanel(state)
            1 -> PositivePanel(state)
            2 -> NegativePanel(state)
        }
    }
}

@Composable
private fun RowScope.SubTab(label: String, index: Int, selected: Int, onSelect: (Int) -> Unit) {
    val activeColor = when (index) {
        0 -> Ui.Primary
        1 -> Ui.Green
        else -> Ui.Red
    }
    val isSelected = selected == index
    Box(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(13.dp))
            .background(if (isSelected) activeColor else Color.Transparent)
            .clickable { onSelect(index) }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (isSelected) Color.White else Ui.TextMid,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

/** Rounded card wrapper shared by the three lists. */
@Composable
private fun ListCard(
    modifier: Modifier = Modifier,
    emptyText: String,
    isEmpty: Boolean,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Ui.Card)
            .border(1.dp, Ui.Border, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        if (isEmpty) {
            EmptyTip(emptyText, Modifier.padding(vertical = 16.dp))
        } else {
            content()
        }
    }
}

@Composable
private fun DailyPanel(state: AppState) {
    var text by remember { mutableStateOf("") }
    var viewDay by remember { mutableStateOf(Dates.startOfDay(System.currentTimeMillis())) }
    val context = LocalContext.current
    val dateStr = Dates.dateStr(viewDay)
    val isToday = Dates.isSameDay(viewDay, System.currentTimeMillis())

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Ui.Panel2)
                    .clickable { viewDay = Dates.addDays(viewDay, -1) },
                contentAlignment = Alignment.Center
            ) { Text("←", color = Ui.TextHi, fontSize = 16.sp) }

            Spacer(Modifier.width(8.dp))

            Text(
                if (isToday) "$dateStr · Today" else dateStr,
                Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(Ui.Panel2)
                    .clickable {
                        val c = Calendar.getInstance().apply { timeInMillis = viewDay }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                viewDay = Calendar.getInstance().apply {
                                    set(y, m, d, 0, 0, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }.timeInMillis
                            },
                            c.get(Calendar.YEAR),
                            c.get(Calendar.MONTH),
                            c.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                color = Ui.TextHi,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.width(8.dp))

            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Ui.Panel2)
                    .clickable { viewDay = Dates.addDays(viewDay, 1) },
                contentAlignment = Alignment.Center
            ) { Text("→", color = Ui.TextHi, fontSize = 16.sp) }
        }

        Spacer(Modifier.height(10.dp))

        if (isToday) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AppTextField(text, { text = it }, Modifier.weight(1f), placeholder = "Add a daily task")
                Spacer(Modifier.width(8.dp))
                AppButton("＋ Add", onClick = {
                    if (text.trim().isNotEmpty()) {
                        state.addDailyTask(text)
                        text = ""
                    }
                }, textSize = 13, bold = true)
            }
            Spacer(Modifier.height(12.dp))
        }

        ListCard(
            Modifier.weight(1f),
            if (isToday) "No daily tasks yet. Add one above." else "Nothing recorded for this day.",
            state.dailyTasks.isEmpty()
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(state.dailyTasks, key = { it.id }) { t ->
                    DailyTaskRow(
                        t = t,
                        done = dateStr in t.completedDates,
                        editable = isToday,
                        onToggle = { state.toggleDaily(t.id) },
                        onDelete = {
                            state.askConfirm("Delete this daily task?") { state.delDaily(t.id) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyTaskRow(
    t: DailyTask,
    done: Boolean,
    editable: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (done) "☑" else "☐",
            if (editable) Modifier.clickable { onToggle() } else Modifier,
            color = if (done) Ui.Green else Ui.TextMid,
            fontSize = 20.sp
        )
        Spacer(Modifier.width(10.dp))
        Text(
            t.name,
            Modifier.weight(1f),
            color = if (done) Ui.TextLow else Ui.TextHi,
            fontSize = 14.sp,
            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
        )
        if (editable) {
            Text(
                "✕",
                Modifier.clickable { onDelete() }.padding(start = 6.dp),
                color = Ui.Red,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun PositivePanel(state: AppState) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppTextField(text, { text = it }, Modifier.weight(1f), placeholder = "Add a one-time goal")
            Spacer(Modifier.width(8.dp))
            AppButton("＋ Add", onClick = {
                if (text.trim().isNotEmpty()) {
                    state.addPositive(text)
                    text = ""
                }
            }, textSize = 13, bold = true)
        }
        Spacer(Modifier.height(12.dp))
        ListCard(Modifier.weight(1f), "No goals yet. Add something you want to finish.", state.positiveTasks.isEmpty()) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(state.positiveTasks, key = { it.id }) { t ->
                    PositiveTaskRow(
                        t = t,
                        onToggle = { state.togglePositive(t.id) },
                        onDelete = {
                            state.askConfirm("Delete this goal?") { state.delPositive(t.id) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PositiveTaskRow(t: PositiveTask, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (t.done) "☑" else "☐",
            Modifier.clickable { onToggle() },
            color = if (t.done) Ui.Green else Ui.TextMid,
            fontSize = 20.sp
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                t.name,
                color = if (t.done) Ui.TextLow else Ui.TextHi,
                fontSize = 14.sp,
                textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None
            )
            if (t.done && t.finishTime != null) {
                Text(
                    "Completed on ${Dates.dateStr(t.finishTime)}",
                    color = Ui.TextLow,
                    fontSize = 12.sp
                )
            }
        }
        Text(
            "✕",
            Modifier.clickable { onDelete() }.padding(start = 6.dp),
            color = Ui.Red,
            fontSize = 16.sp
        )
    }
}

@Composable
private fun NegativePanel(state: AppState) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppTextField(text, { text = it }, Modifier.weight(1f), placeholder = "Add a habit to keep in check")
            Spacer(Modifier.width(8.dp))
            AppButton("＋ Add", onClick = {
                if (text.trim().isNotEmpty()) {
                    state.addNegative(text)
                    text = ""
                }
            }, textSize = 13, bold = true)
        }
        Spacer(Modifier.height(12.dp))
        ListCard(Modifier.weight(1f), "Nothing tracked yet. Add a habit above.", state.negativeBehaviors.isEmpty()) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(state.negativeBehaviors, key = { it.id }) { b ->
                    NegativeRow(
                        b = b,
                        onAdd = { state.addNegativeRecord(b.id) },
                        onUndo = {
                            state.askConfirm("Undo the most recent record?") { state.undoNegativeRecord(b.id) }
                        },
                        onDelete = {
                            state.askConfirm("Delete this habit and all of its records?") { state.delNegative(b.id) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NegativeRow(
    b: NegativeBehavior,
    onAdd: () -> Unit,
    onUndo: () -> Unit,
    onDelete: () -> Unit
) {
    val count = b.records.size
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(b.name, color = Ui.TextHi, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(Ui.RedSoft)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("×$count", color = Ui.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            val lastText = if (count > 0) "Last: ${Dates.fullDateTime(b.records.last())}" else "No records yet"
            Text(lastText, color = Ui.TextLow, fontSize = 12.sp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppButton("+1", onClick = onAdd, container = Ui.Green, textSize = 12)
            AppButton("Undo", onClick = onUndo, container = Ui.Btn, textSize = 12, enabled = count > 0)
            Text(
                "✕",
                Modifier.clickable { onDelete() }.padding(start = 2.dp),
                color = Ui.Red,
                fontSize = 16.sp
            )
        }
    }
}
