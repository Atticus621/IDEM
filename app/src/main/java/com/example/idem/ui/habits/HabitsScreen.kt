package com.example.idem.ui.habits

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.idem.core.Dates
import com.example.idem.data.model.DailyTask
import com.example.idem.data.model.NegativeBehavior
import com.example.idem.data.model.PositiveTask
import com.example.idem.domain.DailyTasks
import com.example.idem.ui.Ui
import com.example.idem.ui.components.AppButton
import com.example.idem.ui.components.AppTextField
import com.example.idem.ui.components.EmptyTip
import java.util.Calendar

@Composable
fun HabitsScreen(vm: HabitsViewModel) {
    var subTab by rememberSaveable { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Ui.Panel2)
                .padding(4.dp),
        ) {
            SubTab("Daily", 0, subTab) { subTab = it }
            SubTab("Positive", 1, subTab) { subTab = it }
            SubTab("Negative", 2, subTab) { subTab = it }
        }
        Spacer(Modifier.height(14.dp))

        when (subTab) {
            0 -> DailyPanel(vm)
            1 -> PositivePanel(vm)
            2 -> NegativePanel(vm)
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
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (isSelected) Color.White else Ui.TextMid,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

/** Rounded card wrapper shared by the three lists. */
@Composable
private fun ListCard(
    modifier: Modifier = Modifier,
    emptyText: String,
    isEmpty: Boolean,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Ui.Card)
            .border(1.dp, Ui.Border, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        if (isEmpty) {
            EmptyTip(emptyText, Modifier.padding(vertical = 16.dp))
        } else {
            content()
        }
    }
}

@Composable
private fun DailyPanel(vm: HabitsViewModel) {
    var text by rememberSaveable { mutableStateOf("") }
    val allTasks by vm.dailyTasks.collectAsState()
    val viewDay = vm.viewDayMillis
    val dateStr = Dates.dateStr(viewDay)
    // Tasks created today must not show as unfinished on earlier days.
    val tasks = remember(allTasks, dateStr) { DailyTasks.forDate(allTasks, dateStr) }
    val isToday = Dates.isSameDay(viewDay, System.currentTimeMillis())

    Column(Modifier.fillMaxSize()) {
        DayNavigator(
            viewDay = viewDay,
            isToday = isToday,
            onPrev = { vm.prevDay() },
            onNext = { vm.nextDay() },
            onToday = { vm.goToday() },
            onPick = { y, m, d -> vm.setViewDay(y, m, d) },
        )

        Spacer(Modifier.height(10.dp))

        if (isToday) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AppTextField(text, { text = it }, Modifier.weight(1f), placeholder = "Add a daily task")
                Spacer(Modifier.width(8.dp))
                AppButton("＋ Add", onClick = {
                    if (text.trim().isNotEmpty()) {
                        vm.addDaily(text)
                        text = ""
                    }
                }, textSize = 13, bold = true)
            }
            Spacer(Modifier.height(12.dp))
        }

        ListCard(
            Modifier.weight(1f),
            if (isToday) "No daily tasks yet. Add one above." else "Nothing recorded for this day.",
            tasks.isEmpty(),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(tasks, key = { it.id }) { task ->
                    DailyTaskRow(
                        task = task,
                        done = dateStr in task.completedDates,
                        completedAt = task.completionTimes[dateStr],
                        editable = isToday,
                        onToggle = { vm.toggleDaily(task.id) },
                        onDelete = { vm.deleteDaily(task.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DayNavigator(
    viewDay: Long,
    isToday: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onPick: (Int, Int, Int) -> Unit,
) {
    // Kept as a tiny wrapper so the date picker wiring stays in one place.
    val context = LocalContext.current
    val dateStr = Dates.dateStr(viewDay)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Ui.Panel2)
                .clickable { onPrev() },
            contentAlignment = Alignment.Center,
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
                        { _, y, m, d -> onPick(y, m, d) },
                        c.get(Calendar.YEAR),
                        c.get(Calendar.MONTH),
                        c.get(Calendar.DAY_OF_MONTH),
                    ).show()
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            color = Ui.TextHi,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )

        Spacer(Modifier.width(8.dp))

        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Ui.Panel2)
                .clickable { onNext() },
            contentAlignment = Alignment.Center,
        ) { Text("→", color = Ui.TextHi, fontSize = 16.sp) }

        Spacer(Modifier.width(8.dp))

        AppButton(
            "Today",
            onClick = onToday,
            container = Ui.PrimarySoft,
            textSize = 12,
        )
    }
}

@Composable
private fun DailyTaskRow(
    task: DailyTask,
    done: Boolean,
    completedAt: Long?,
    editable: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (done) "☑" else "☐",
            if (editable) Modifier.clickable { onToggle() } else Modifier,
            color = if (done) Ui.Green else Ui.TextMid,
            fontSize = 20.sp,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                task.name,
                color = if (done) Ui.TextLow else Ui.TextHi,
                fontSize = 14.sp,
                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
            )
            if (done) {
                Text(
                    if (completedAt != null) "Completed at ${Dates.hhmm(completedAt)}" else "Completed",
                    color = Ui.TextLow,
                    fontSize = 11.sp,
                )
            }
        }
        if (editable) {
            Text(
                "✕",
                Modifier.clickable { onDelete() }.padding(start = 6.dp),
                color = Ui.Red,
                fontSize = 16.sp,
            )
        }
    }
}

@Composable
private fun PositivePanel(vm: HabitsViewModel) {
    var text by rememberSaveable { mutableStateOf("") }
    val tasks by vm.positiveTasks.collectAsState()

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppTextField(text, { text = it }, Modifier.weight(1f), placeholder = "Add a one-time goal")
            Spacer(Modifier.width(8.dp))
            AppButton("＋ Add", onClick = {
                if (text.trim().isNotEmpty()) {
                    vm.addPositive(text)
                    text = ""
                }
            }, textSize = 13, bold = true)
        }
        Spacer(Modifier.height(12.dp))
        ListCard(
            Modifier.weight(1f),
            "No goals yet. Add something you want to finish.",
            tasks.isEmpty(),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(tasks, key = { it.id }) { task ->
                    PositiveTaskRow(
                        task = task,
                        onToggle = { vm.togglePositive(task.id) },
                        onDelete = { vm.deletePositive(task.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PositiveTaskRow(task: PositiveTask, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (task.done) "☑" else "☐",
            Modifier.clickable { onToggle() },
            color = if (task.done) Ui.Green else Ui.TextMid,
            fontSize = 20.sp,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                task.name,
                color = if (task.done) Ui.TextLow else Ui.TextHi,
                fontSize = 14.sp,
                textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
            )
            if (task.createTime > 0) {
                Text(
                    "Created ${Dates.dateStr(task.createTime)} ${Dates.hhmm(task.createTime)}",
                    color = Ui.TextLow,
                    fontSize = 11.sp,
                )
            }
            if (task.done && task.finishTime != null) {
                Text(
                    "Completed ${Dates.dateStr(task.finishTime)} ${Dates.hhmm(task.finishTime)}",
                    color = Ui.TextLow,
                    fontSize = 11.sp,
                )
            }
        }
        Text(
            "✕",
            Modifier.clickable { onDelete() }.padding(start = 6.dp),
            color = Ui.Red,
            fontSize = 16.sp,
        )
    }
}

@Composable
private fun NegativePanel(vm: HabitsViewModel) {
    var text by rememberSaveable { mutableStateOf("") }
    val behaviors by vm.negativeBehaviors.collectAsState()

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppTextField(text, { text = it }, Modifier.weight(1f), placeholder = "Add a habit to keep in check")
            Spacer(Modifier.width(8.dp))
            AppButton("＋ Add", onClick = {
                if (text.trim().isNotEmpty()) {
                    vm.addNegative(text)
                    text = ""
                }
            }, textSize = 13, bold = true)
        }
        Spacer(Modifier.height(12.dp))
        ListCard(
            Modifier.weight(1f),
            "Nothing tracked yet. Add a habit above.",
            behaviors.isEmpty(),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(behaviors, key = { it.id }) { behavior ->
                    NegativeRow(
                        behavior = behavior,
                        onAdd = { vm.addNegativeRecord(behavior.id) },
                        onUndo = { vm.undoNegativeRecord(behavior.id) },
                        onDelete = { vm.deleteNegative(behavior.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NegativeRow(
    behavior: NegativeBehavior,
    onAdd: () -> Unit,
    onUndo: () -> Unit,
    onDelete: () -> Unit,
) {
    val count = behavior.records.size
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(behavior.name, color = Ui.TextHi, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(Ui.RedSoft)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text("×$count", color = Ui.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            val lastText = if (count > 0) {
                "Last: ${Dates.fullDateTime(behavior.records.last())}"
            } else {
                "No records yet"
            }
            Text(lastText, color = Ui.TextLow, fontSize = 12.sp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppButton("+1", onClick = onAdd, container = Ui.Green, textSize = 12)
            AppButton("Undo", onClick = onUndo, container = Ui.Btn, textSize = 12, enabled = count > 0)
            Text(
                "✕",
                Modifier.clickable { onDelete() }.padding(start = 2.dp),
                color = Ui.Red,
                fontSize = 16.sp,
            )
        }
    }
}
