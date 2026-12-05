package com.example.idem.ui.week

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.idem.core.Dates
import com.example.idem.data.model.Label
import com.example.idem.ui.Ui
import com.example.idem.ui.components.AppButton
import com.example.idem.ui.components.AppTextField
import com.example.idem.ui.components.Modal
import java.util.Calendar

@Composable
fun EventDialog(vm: WeekViewModel) {
    val context = LocalContext.current
    val isEditing = vm.dialog is EventDialogState.Edit
    val categories by vm.weekCategories.collectAsState()
    val startCal = remember { Calendar.getInstance().apply { timeInMillis = vm.dialogInitialStartMillis() } }
    val endCal = remember { Calendar.getInstance().apply { timeInMillis = vm.dialogInitialEndMillis() } }

    var name by remember { mutableStateOf(vm.editingEvent()?.title ?: "") }
    var location by remember { mutableStateOf(vm.editingEvent()?.location ?: "") }
    var remind by remember { mutableStateOf(vm.editingEvent()?.remind ?: false) }
    var startHour by remember { mutableStateOf(Dates.pad2(startCal.get(Calendar.HOUR_OF_DAY))) }
    var startMinute by remember { mutableStateOf(Dates.pad2(startCal.get(Calendar.MINUTE))) }
    var endHour by remember { mutableStateOf(Dates.pad2(endCal.get(Calendar.HOUR_OF_DAY))) }
    var endMinute by remember { mutableStateOf(Dates.pad2(endCal.get(Calendar.MINUTE))) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* ignored; toggle still applies, notification just won't show if denied */ }

    Modal(onDismiss = { vm.closeEventDialog() }) {
        Text(
            if (isEditing) "✏️ Edit Event" else "📅 Add Event",
            color = Ui.TextHi,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(18.dp))

        Text("Category", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            categories.forEach { label ->
                WeekLabelChip(label, label.name == vm.selectedCategory?.name) {
                    vm.selectCategory(label)
                }
            }
        }
        Text(
            "＋ 管理分类",
            Modifier.clickable { vm.openCategoryManager() }.padding(top = 4.dp),
            color = Ui.Primary,
            fontSize = 12.sp,
        )

        Spacer(Modifier.height(14.dp))
        Text("Name", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        AppTextField(name, { name = it }, Modifier.fillMaxWidth(), placeholder = "e.g. 数学期中考试")

        Spacer(Modifier.height(14.dp))
        Text("Location (optional)", color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        AppTextField(location, { location = it }, Modifier.fillMaxWidth(), placeholder = "@综合一号教学楼354")

        TimeFields(
            label = "Start time",
            hour = startHour,
            minute = startMinute,
            onHour = { startHour = it },
            onMinute = { startMinute = it },
        )
        TimeFields(
            label = "End time",
            hour = endHour,
            minute = endMinute,
            onHour = { endHour = it },
            onMinute = { endMinute = it },
        )
        Text(
            "Use two digits, e.g. 08:05. Hour 00–23, minute 00–59.",
            color = Ui.TextLow,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 5.dp),
        )

        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().clickable {
                if (!remind && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                remind = !remind
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (remind) "🔔" else "🔕", fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Text("开始前 30 分钟提醒", color = if (remind) Ui.Primary else Ui.TextMid, fontSize = 13.sp)
        }

        if (isEditing) {
            Spacer(Modifier.height(14.dp))
            AppButton(
                "🗑 Delete event",
                onClick = { vm.deleteEditingEvent() },
                container = Ui.Red,
                modifier = Modifier.fillMaxWidth(),
                textSize = 14,
            )
        }

        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton(
                "Save",
                onClick = {
                    vm.saveEvent(name, startHour, startMinute, endHour, endMinute, location, remind)
                },
                container = Ui.Primary,
                modifier = Modifier.weight(1f),
                textSize = 15,
                bold = true,
            )
            AppButton(
                "Cancel",
                onClick = { vm.closeEventDialog() },
                container = Ui.Btn,
                modifier = Modifier.weight(1f),
                textSize = 15,
            )
        }
    }
}

@Composable
private fun TimeFields(
    label: String,
    hour: String,
    minute: String,
    onHour: (String) -> Unit,
    onMinute: (String) -> Unit,
) {
    Spacer(Modifier.height(14.dp))
    Text(label, color = Ui.TextMid, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        AppTextField(
            hour,
            { onHour(it.filter { c -> c.isDigit() }.take(2)) },
            Modifier.width(72.dp),
            placeholder = "HH",
            keyboardType = KeyboardType.Number,
        )
        Text(":", color = Ui.TextMid, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 8.dp))
        AppTextField(
            minute,
            { onMinute(it.filter { c -> c.isDigit() }.take(2)) },
            Modifier.width(72.dp),
            placeholder = "MM",
            keyboardType = KeyboardType.Number,
        )
    }
}

@Composable
fun WeekLabelChip(label: Label, selected: Boolean, onClick: () -> Unit) {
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
