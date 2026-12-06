package com.example.idem.ui.habits

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.core.Dates
import com.example.idem.data.model.DailyTask
import com.example.idem.data.model.Label
import com.example.idem.data.model.NegativeBehavior
import com.example.idem.data.model.PositiveTask
import com.example.idem.domain.DailyTasks
import com.example.idem.domain.HabitRules
import com.example.idem.ui.Ui
import com.example.idem.ui.components.AppButton
import com.example.idem.ui.components.AppTextField
import com.example.idem.ui.components.EmptyTip
import com.example.idem.ui.components.Modal
import java.util.Calendar

@Composable
fun HabitsScreen(vm: HabitsViewModel) {
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    val labels by vm.habitLabels.collectAsState()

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

        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
            Text(
                if (labels.isEmpty()) "＋ Add habit labels" else "🏷 Manage labels",
                Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .clickable { vm.openLabelManager() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                color = Ui.Primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(Modifier.height(8.dp))

        when (subTab) {
            0 -> DailyPanel(vm, labels)
            1 -> PositivePanel(vm, labels)
            2 -> NegativePanel(vm, labels)
        }
    }

    if (vm.showLabelManager) HabitLabelDialog(vm)
    if (vm.editTarget != null) HabitEditDialog(vm)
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

// ---------- daily ----------

@Composable
private fun DailyPanel(vm: HabitsViewModel, labels: List<Label>) {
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
                    val count = HabitRules.countOn(task, dateStr)
                    val target = HabitRules.targetOf(task)
                    DailyTaskRow(
                        task = task,
                        count = count,
                        target = target,
                        completedAt = task.completionTimes[dateStr],
                        label = labelFor(labels, task.labelName),
                        editable = isToday,
                        onIncrement = { vm.incrementDaily(task.id) },
                        onDecrement = { vm.decrementDaily(task.id) },
                        onEdit = { vm.openEditDaily(task.id) },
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
    count: Int,
    target: Int,
    completedAt: Long?,
    label: Label?,
    editable: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val done = count >= target
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProgressTick(
            count = count,
            target = target,
            done = done,
            enabled = editable,
            onClick = onIncrement,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    task.name,
                    Modifier.weight(1f, fill = false),
                    color = if (done) Ui.TextLow else Ui.TextHi,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                )
                if (label != null) {
                    Spacer(Modifier.width(6.dp))
                    HabitLabelChip(label)
                }
            }
            val progress = progressText(count, target, "today")
            if (progress.isNotEmpty()) {
                Text(
                    if (completedAt != null) "$progress · last ${Dates.hhmm(completedAt)}" else progress,
                    color = Ui.TextLow,
                    fontSize = 11.sp,
                )
            }
        }
        if (editable) {
            if (count > 0) MiniAction("−", Ui.TextMid, onDecrement)
            MiniAction("✎", Ui.TextMid, onEdit)
            MiniAction("✕", Ui.Red, onDelete)
        }
    }
}

// ---------- positive ----------

@Composable
private fun PositivePanel(vm: HabitsViewModel, labels: List<Label>) {
    var text by rememberSaveable { mutableStateOf("") }
    val tasks by vm.positiveTasks.collectAsState()

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppTextField(text, { value -> text = value }, Modifier.weight(1f), placeholder = "Add a one-time goal")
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
                        count = HabitRules.countOf(task),
                        target = HabitRules.targetOf(task),
                        label = labelFor(labels, task.labelName),
                        onIncrement = { vm.incrementPositive(task.id) },
                        onDecrement = { vm.decrementPositive(task.id) },
                        onEdit = { vm.openEditPositive(task.id) },
                        onDelete = { vm.deletePositive(task.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PositiveTaskRow(
    task: PositiveTask,
    count: Int,
    target: Int,
    label: Label?,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val done = count >= target
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProgressTick(count = count, target = target, done = done, enabled = true, onClick = onIncrement)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    task.name,
                    Modifier.weight(1f, fill = false),
                    color = if (done) Ui.TextLow else Ui.TextHi,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                )
                if (label != null) {
                    Spacer(Modifier.width(6.dp))
                    HabitLabelChip(label)
                }
            }
            val progress = progressText(count, target, "completed")
            if (progress.isNotEmpty()) {
                Text(progress, color = Ui.TextLow, fontSize = 11.sp)
            }
            if (task.createTime > 0) {
                Text(
                    "Created ${Dates.dateStr(task.createTime)} ${Dates.hhmm(task.createTime)}",
                    color = Ui.TextLow,
                    fontSize = 11.sp,
                )
            }
            if (task.finishTime != null) {
                Text(
                    "Last completed ${Dates.dateStr(task.finishTime)} ${Dates.hhmm(task.finishTime)}",
                    color = Ui.TextLow,
                    fontSize = 11.sp,
                )
            }
        }
        if (count > 0) MiniAction("−", Ui.TextMid, onDecrement)
        MiniAction("✎", Ui.TextMid, onEdit)
        MiniAction("✕", Ui.Red, onDelete)
    }
}

// ---------- negative ----------

@Composable
private fun NegativePanel(vm: HabitsViewModel, labels: List<Label>) {
    var text by rememberSaveable { mutableStateOf("") }
    val behaviors by vm.negativeBehaviors.collectAsState()
    val today = vm.todayMillis

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppTextField(text, { value -> text = value }, Modifier.weight(1f), placeholder = "Add a habit to keep in check")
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
                        todayCount = HabitRules.countOn(behavior, today),
                        limit = HabitRules.limitOf(behavior),
                        label = labelFor(labels, behavior.labelName),
                        onAdd = { vm.addNegativeRecord(behavior.id) },
                        onUndo = { vm.undoNegativeRecord(behavior.id) },
                        onEdit = { vm.openEditNegative(behavior.id) },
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
    todayCount: Int,
    limit: Int,
    label: Label?,
    onAdd: () -> Unit,
    onUndo: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val total = behavior.records.size
    val over = todayCount > limit
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    behavior.name,
                    Modifier.weight(1f, fill = false),
                    color = Ui.TextHi,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(6.dp))
                if (label != null) {
                    HabitLabelChip(label)
                    Spacer(Modifier.width(6.dp))
                }
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(if (over) Ui.Red else Ui.RedSoft)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        "$todayCount / $limit",
                        color = if (over) Color.White else Ui.Red,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            val detail = when {
                over -> "Over the daily limit by ${todayCount - limit}"
                total == 0 -> "No records yet"
                else -> "All time: $total · last ${Dates.fullDateTime(behavior.records.last())}"
            }
            Text(detail, color = if (over) Ui.Red else Ui.TextLow, fontSize = 12.sp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppButton("+1", onClick = onAdd, container = Ui.Green, textSize = 12)
            AppButton("Undo", onClick = onUndo, container = Ui.Btn, textSize = 12, enabled = total > 0)
            MiniAction("✎", Ui.TextMid, onEdit)
            MiniAction("✕", Ui.Red, onDelete)
        }
    }
}

// ---------- edit dialog ----------

@Composable
private fun HabitEditDialog(vm: HabitsViewModel) {
    val labels by vm.habitLabels.collectAsState()
    val daily = vm.editingDaily()
    val positive = vm.editingPositive()
    val negative = vm.editingNegative()
    if (daily == null && positive == null && negative == null) return

    val initialName = daily?.name ?: positive?.name ?: negative?.name.orEmpty()
    val initialCount = daily?.target ?: positive?.target ?: negative?.limit ?: 1
    val initialLabel = daily?.labelName ?: positive?.labelName ?: negative?.labelName.orEmpty()
    val countLabel = when {
        daily != null -> "Times per day"
        positive != null -> "Times to finish"
        else -> "Daily limit"
    }
    val title = when {
        daily != null -> "Edit daily task"
        positive != null -> "Edit goal"
        else -> "Edit negative habit"
    }

    var name by remember(vm.editTarget) { mutableStateOf(initialName) }
    var count by remember(vm.editTarget) { mutableIntStateOf(initialCount.coerceAtLeast(1)) }
    var labelName by remember(vm.editTarget) { mutableStateOf(initialLabel) }

    Modal(onDismiss = { vm.closeEdit() }) {
        Text(title, color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))

        Text("Name", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        AppTextField(name, { name = it }, Modifier.fillMaxWidth(), placeholder = "Name")

        Spacer(Modifier.height(14.dp))
        Text(countLabel, color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton("−") { count = (count - 1).coerceAtLeast(1) }
            Text(
                "$count",
                Modifier.width(44.dp),
                color = Ui.TextHi,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            StepButton("＋") { count = (count + 1).coerceAtMost(99) }
            Spacer(Modifier.width(10.dp))
            Text(
                when {
                    daily != null -> "Complete this many times a day"
                    positive != null -> "Extra completions still count"
                    else -> "Records above the limit are marked red"
                },
                color = Ui.TextLow,
                fontSize = 11.sp,
            )
        }

        Spacer(Modifier.height(14.dp))
        Text("Label", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        if (labels.isEmpty()) {
            Text(
                "No habit labels yet — use “Manage labels” on the Habits page.",
                color = Ui.TextLow,
                fontSize = 12.sp,
            )
        } else {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                labels.forEach { label ->
                    SelectableHabitLabelChip(
                        label = label,
                        selected = label.name == labelName,
                        onClick = {
                            labelName = if (labelName == label.name) "" else label.name
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton(
                "Save",
                onClick = { vm.saveEdit(name, count, labelName) },
                container = Ui.Primary,
                modifier = Modifier.weight(1f),
                textSize = 15,
                bold = true,
                enabled = name.trim().isNotEmpty(),
            )
            AppButton(
                "Cancel",
                onClick = { vm.closeEdit() },
                container = Ui.Btn,
                modifier = Modifier.weight(1f),
                textSize = 15,
            )
        }
    }
}

@Composable
private fun StepButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Ui.Panel2)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Ui.TextHi, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------- small shared pieces ----------

@Composable
private fun ProgressTick(
    count: Int,
    target: Int,
    done: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val background = when {
        done -> Ui.Green
        count > 0 -> Ui.GreenSoft
        else -> Ui.Btn
    }
    val contentColor = when {
        done -> Color.White
        count > 0 -> Ui.Green
        else -> Ui.TextMid
    }
    Box(
        Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            when {
                done -> "✓"
                count > 0 -> "$count"
                else -> "＋"
            },
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun MiniAction(text: String, color: Color, onClick: () -> Unit) {
    Text(
        text,
        Modifier
            .clickable { onClick() }
            .padding(horizontal = 5.dp, vertical = 4.dp),
        color = color,
        fontSize = 16.sp,
    )
}

@Composable
private fun HabitLabelChip(label: Label) {
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Ui.parse(label.color).copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(Ui.parse(label.color)),
        )
        Spacer(Modifier.width(4.dp))
        Text(label.name, color = Ui.parse(label.color), fontSize = 9.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SelectableHabitLabelChip(label: Label, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Ui.PrimarySoft else Ui.Btn)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Ui.parse(label.color)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label.name,
            color = if (selected) Ui.Primary else Ui.TextMid,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

private fun labelFor(labels: List<Label>, name: String): Label? =
    if (name.isEmpty()) null else labels.firstOrNull { it.name == name } ?: Label(name, "#94a3b8")

private fun progressText(count: Int, target: Int, unit: String): String =
    if (count > 0) "$count / $target $unit" else if (target > 1) "Target $target $unit" else ""
