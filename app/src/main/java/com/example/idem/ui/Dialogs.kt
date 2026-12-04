package com.example.idem.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.idem.AppState
import com.example.idem.data.Defaults
import com.example.idem.data.Label
import com.example.idem.util.Dates
import java.util.Calendar

// ---------------- Record modal ----------------

@Composable
fun RecordDialog(state: AppState) {
    var hourText by remember { mutableStateOf("") }
    var minuteText by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf(50) }

    LaunchedEffect(Unit) {
        if (state.calendarMode) {
            val s = state.pendingCalendarStart
            if (s != null) {
                val c = Calendar.getInstance().apply { timeInMillis = s }
                hourText = Dates.pad2(c.get(Calendar.HOUR_OF_DAY))
                minuteText = Dates.pad2(c.get(Calendar.MINUTE))
            }
        }
    }

    Modal(onDismiss = { state.showRecordModal = false }) {
        Text(
            if (state.calendarMode) "📅 添加日历事件" else "📌 添加记录",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(18.dp))

        Text("主标签（事项）", color = Color(0xFFDDDDDD), fontSize = 14.sp)
        Spacer(Modifier.height(6.dp))
        AppButton(
            text = state.selectedMain?.let { "● ${it.name}" } ?: "选择主标签",
            onClick = {
                state.labelPickerType = "main"
                state.showLabelPicker = true
            },
            container = Ui.Btn
        )

        Spacer(Modifier.height(14.dp))
        Text("副标签", color = Color(0xFFDDDDDD), fontSize = 14.sp)
        Spacer(Modifier.height(6.dp))
        AppButton(
            text = state.selectedSub?.let { "● ${it.name}" } ?: "选择副标签",
            onClick = {
                state.labelPickerType = "sub"
                state.showLabelPicker = true
            },
            container = Ui.Btn
        )
        Text("可自由选择副标签", color = Ui.TextLow, fontSize = 12.sp)

        if (state.calendarMode) {
            Spacer(Modifier.height(14.dp))
            Text("事件时长", color = Color(0xFFDDDDDD), fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    30 to "30分钟", 50 to "50分钟", 60 to "1小时",
                    90 to "1.5小时", 120 to "2小时", 180 to "3小时"
                ).forEach { (v, label) ->
                    DurationChip(label, duration == v) { duration = v }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            if (state.calendarMode) "事件开始时间" else "记录时刻（不填写则使用当前时间）",
            color = Color(0xFFDDDDDD),
            fontSize = 14.sp
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTextField(
                hourText,
                { hourText = it.filter { c -> c.isDigit() }.take(2) },
                Modifier.width(76.dp),
                placeholder = "时",
                keyboardType = KeyboardType.Number
            )
            Text("时", color = Ui.TextMid, fontSize = 14.sp)
            Spacer(Modifier.width(9.dp))
            AppTextField(
                minuteText,
                { minuteText = it.filter { c -> c.isDigit() }.take(2) },
                Modifier.width(76.dp),
                placeholder = "分",
                keyboardType = KeyboardType.Number
            )
            Text("分", color = Ui.TextMid, fontSize = 14.sp)
        }
        Text(
            "直接输入两位数字，例如 08 时 05 分；小时 00–23，分钟 00–59",
            color = Ui.TextLow,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 5.dp)
        )

        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton(
                "✅ 确定",
                onClick = {
                    val err = state.saveRecord(hourText, minuteText, duration)
                    if (err != null) state.alert(err)
                },
                container = Ui.Primary,
                modifier = Modifier.weight(1f),
                textSize = 15
            )
            AppButton(
                "取消",
                onClick = { state.showRecordModal = false },
                container = Ui.Btn,
                modifier = Modifier.weight(1f),
                textSize = 15
            )
        }
    }
}

@Composable
private fun DurationChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Ui.Primary else Ui.Btn)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

// ---------------- Label picker ----------------

@Composable
fun LabelPickerDialog(state: AppState) {
    val type = state.labelPickerType
    val list = if (type == "main") state.mainLabels else state.subLabels
    var newName by remember { mutableStateOf("") }
    var newColor by remember { mutableStateOf("#60a5fa") }
    var showNewPalette by remember { mutableStateOf(false) }

    Modal(onDismiss = { state.showLabelPicker = false }) {
        Text(
            if (type == "main") "选择主标签" else "选择副标签",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "点击标签名称选中；点击左侧色块改颜色；✎ 改名称；✕ 删除。",
            color = Ui.TextLow,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(10.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, Ui.Border)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            list.forEachIndexed { idx, label ->
                LabelRow(label, idx, type, state)
            }

            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                AppTextField(newName, { newName = it }, Modifier.weight(1f), placeholder = "新增标签名称")
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Ui.parse(newColor))
                        .clickable { showNewPalette = !showNewPalette }
                )
                Spacer(Modifier.width(8.dp))
                AppButton("＋ 添加", onClick = {
                    val err = state.addLabel(type, newName, newColor)
                    if (err != null) state.alert(err) else newName = ""
                }, container = Ui.Green, textSize = 13)
            }
            if (showNewPalette) {
                Spacer(Modifier.height(8.dp))
                PaletteGrid(newColor) { hex -> newColor = hex }
            }
        }

        Spacer(Modifier.height(18.dp))
        AppButton("关闭", onClick = { state.showLabelPicker = false }, container = Ui.Btn, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LabelRow(label: Label, idx: Int, type: String, state: AppState) {
    var showPalette by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf(label.name) }

    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Ui.parse(label.color))
                    .clickable { showPalette = !showPalette }
            )
            Spacer(Modifier.width(10.dp))

            if (editing) {
                AppTextField(editText, { editText = it }, Modifier.weight(1f))
                Text(
                    "✓",
                    Modifier
                        .clickable {
                            val err = state.renameLabel(type, idx, editText)
                            if (err != null) state.alert(err) else editing = false
                        }
                        .padding(start = 8.dp),
                    color = Ui.Green,
                    fontSize = 18.sp
                )
            } else {
                Text(
                    label.name,
                    Modifier
                        .weight(1f)
                        .clickable {
                            if (type == "main") state.selectMain(label) else state.selectSub(label)
                            state.showLabelPicker = false
                        },
                    color = Color.White,
                    fontSize = 14.sp
                )
                Text(
                    "✎",
                    Modifier
                        .clickable { editing = true; editText = label.name }
                        .padding(start = 8.dp),
                    color = Ui.TextMid,
                    fontSize = 16.sp
                )
            }

            Spacer(Modifier.width(8.dp))
            Text(
                "✕",
                Modifier.clickable {
                    state.askConfirm("确定删除标签“${label.name}”吗？") { state.deleteLabel(type, idx) }
                },
                color = Color(0xFFF87171),
                fontSize = 16.sp
            )
        }
        if (showPalette) {
            Spacer(Modifier.height(8.dp))
            PaletteGrid(label.color) { hex -> state.setLabelColor(type, idx, hex) }
        }
    }
}

@Composable
private fun PaletteGrid(selected: String, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Defaults.palette.chunked(8).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { hex ->
                    val isSel = hex.lowercase() == selected.lowercase()
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Ui.parse(hex))
                            .then(
                                if (isSel) Modifier.border(2.dp, Color.White)
                                else Modifier.border(0.dp, Color.Transparent)
                            )
                            .clickable { onPick(hex) }
                    )
                }
            }
        }
    }
}

// ---------------- Settings ----------------

@Composable
fun SettingsDialog(state: AppState) {
    var showExport by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }

    Modal(onDismiss = { state.showSettings = false }) {
        Text("⚙ 设置", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        AppButton(
            "🗑 清空本工具全部数据",
            onClick = {
                state.askConfirm("⚠️确定清空本工具的全部数据？标签、记录、任务追踪都会删除。") {
                    state.clearAll()
                    state.alert("✅ 本地数据已清空！")
                }
            },
            container = Ui.Btn,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        AppButton("📤 导出全部备份", onClick = { showExport = true }, container = Ui.Btn, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        AppButton("📥 导入备份", onClick = { showImport = true }, container = Ui.Btn, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        AppButton("关闭", onClick = { state.showSettings = false }, container = Ui.Primary, modifier = Modifier.fillMaxWidth())
    }

    if (showExport) ExportDialog(state) { showExport = false }
    if (showImport) ImportDialog(state) { showImport = false }
}

@Composable
private fun ExportDialog(state: AppState, onClose: () -> Unit) {
    val context = LocalContext.current
    val json = remember { state.exportJson() }

    Modal(onDismiss = onClose) {
        Text("📤 导出备份", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("已生成备份 JSON，可复制或分享保存。", color = Ui.TextLow, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1F2937))
                .padding(10.dp)
        ) {
            Text(json, color = Ui.TextMid, fontSize = 11.sp)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton("复制", onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("backup", json))
                state.alert("✅ 已复制到剪贴板！")
            }, container = Ui.Primary, modifier = Modifier.weight(1f))
            AppButton("分享", onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, json)
                }
                context.startActivity(Intent.createChooser(intent, "导出备份"))
            }, container = Ui.Btn, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        AppButton("关闭", onClick = onClose, container = Ui.Btn, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ImportDialog(state: AppState, onClose: () -> Unit) {
    var text by remember { mutableStateOf("") }

    Modal(onDismiss = onClose) {
        Text("📥 导入备份", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("粘贴之前导出的 JSON 备份内容，导入将覆盖当前全部数据。", color = Ui.TextLow, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        AppTextField(
            text,
            { text = it },
            Modifier.fillMaxWidth().height(160.dp),
            placeholder = "粘贴 JSON 内容…",
            singleLine = false
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton("确定导入", onClick = {
                state.askConfirm("⚠️导入将覆盖本工具的全部数据！确定吗？") {
                    val err = state.importJson(text)
                    if (err != null) {
                        state.alert(err)
                    } else {
                        state.alert("✅ 导入完成！")
                        onClose()
                    }
                }
            }, container = Ui.Primary, modifier = Modifier.weight(1f))
            AppButton("取消", onClick = onClose, container = Ui.Btn, modifier = Modifier.weight(1f))
        }
    }
}
