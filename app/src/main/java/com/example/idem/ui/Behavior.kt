package com.example.idem.ui

import androidx.compose.foundation.background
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
                .clip(RoundedCornerShape(10.dp))
                .background(Ui.Panel2)
        ) {
            SubTab("每日任务", 0, subTab) { subTab = it }
            SubTab("积极行为", 1, subTab) { subTab = it }
            SubTab("消极行为", 2, subTab) { subTab = it }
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
    val activeColor = if (index == 2) Color(0xFFEF4444) else Ui.Green
    Box(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected == index) activeColor else Color.Transparent)
            .clickable { onSelect(index) }
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun DailyPanel(state: AppState) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppTextField(text, { text = it }, Modifier.weight(1f), placeholder = "添加每日任务（每天自动重置）")
            Spacer(Modifier.width(6.dp))
            AppButton("➕添加", onClick = {
                if (text.trim().isNotEmpty()) {
                    state.addDailyTask(text)
                    text = ""
                }
            })
        }
        Spacer(Modifier.height(12.dp))
        if (state.dailyTasks.isEmpty()) {
            EmptyTip("暂无每日任务，添加后每天自动重置")
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(state.dailyTasks, key = { it.id }) { t ->
                    DailyTaskRow(
                        t = t,
                        onToggle = { state.toggleDaily(t.id) },
                        onDelete = {
                            state.askConfirm("确定删除这个每日任务？") { state.delDaily(t.id) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyTaskRow(t: DailyTask, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (t.done) "☑" else "☐",
            Modifier.clickable { onToggle() },
            color = Color.White,
            fontSize = 20.sp
        )
        Spacer(Modifier.width(10.dp))
        Text(
            t.name,
            Modifier.weight(1f),
            color = if (t.done) Color(0xFF888888) else Color.White,
            fontSize = 14.sp,
            textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None
        )
        Text("✕", Modifier.clickable { onDelete() }, color = Color(0xFFF87171), fontSize = 16.sp)
    }
}

@Composable
private fun PositivePanel(state: AppState) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppTextField(text, { text = it }, Modifier.weight(1f), placeholder = "添加积极目标（一次性完成）")
            Spacer(Modifier.width(6.dp))
            AppButton("➕添加", onClick = {
                if (text.trim().isNotEmpty()) {
                    state.addPositive(text)
                    text = ""
                }
            })
        }
        Spacer(Modifier.height(12.dp))
        if (state.positiveTasks.isEmpty()) {
            EmptyTip("暂无积极目标，添加长期想要完成的事")
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(state.positiveTasks, key = { it.id }) { t ->
                    PositiveTaskRow(
                        t = t,
                        onToggle = { state.togglePositive(t.id) },
                        onDelete = {
                            state.askConfirm("确定删除这个积极目标？") { state.delPositive(t.id) }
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
            color = Color.White,
            fontSize = 20.sp
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                t.name,
                color = if (t.done) Color(0xFF888888) else Color.White,
                fontSize = 14.sp,
                textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None
            )
            if (t.done && t.finishTime != null) {
                val c = Calendar.getInstance().apply { timeInMillis = t.finishTime }
                Text(
                    "完成于 ${c.get(Calendar.YEAR)}/${c.get(Calendar.MONTH) + 1}/${c.get(Calendar.DAY_OF_MONTH)}",
                    color = Ui.TextLow,
                    fontSize = 13.sp
                )
            }
        }
        Text("✕", Modifier.clickable { onDelete() }, color = Color(0xFFF87171), fontSize = 16.sp)
    }
}

@Composable
private fun NegativePanel(state: AppState) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppTextField(text, { text = it }, Modifier.weight(1f), placeholder = "添加需要控制的行为")
            Spacer(Modifier.width(6.dp))
            AppButton("➕添加", onClick = {
                if (text.trim().isNotEmpty()) {
                    state.addNegative(text)
                    text = ""
                }
            })
        }
        Spacer(Modifier.height(12.dp))
        if (state.negativeBehaviors.isEmpty()) {
            EmptyTip("暂无记录项，添加需要控制的行为")
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(state.negativeBehaviors, key = { it.id }) { b ->
                    NegativeRow(
                        b = b,
                        onAdd = { state.addNegativeRecord(b.id) },
                        onUndo = {
                            state.askConfirm("撤销最近一次记录？") { state.undoNegativeRecord(b.id) }
                        },
                        onDelete = {
                            state.askConfirm("确定删除这个行为及其全部记录？") { state.delNegative(b.id) }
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
                Text(b.name, color = Color.White, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(Ui.Panel2)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("$count 次", color = Color(0xFFFCA5A5), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            val lastText = if (count > 0) "最近：${Dates.fullDateTime(b.records.last())}" else "暂无记录"
            Text(lastText, color = Ui.TextLow, fontSize = 13.sp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppButton("+1", onClick = onAdd, container = Ui.Green, textSize = 13)
            AppButton("撤销", onClick = onUndo, container = Color(0xFF64748B), textSize = 12, enabled = count > 0)
            Text("✕", Modifier.clickable { onDelete() }, color = Color(0xFFF87171), fontSize = 16.sp)
        }
    }
}
