package com.example.idem.ui.settings

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.idem.data.model.AppInfo
import com.example.idem.ui.Ui
import com.example.idem.ui.components.AppButton
import com.example.idem.ui.components.AppTextField
import com.example.idem.ui.components.Modal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(vm: SettingsViewModel) {
    var showExport by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    val busy = vm.busy
    val context = LocalContext.current

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (Settings.canDrawOverlays(context)) {
            vm.updateQuickAddEnabled(true)
        } else {
            vm.notify(
                "“Display over other apps” is required for the lock-screen quick-add card.",
            )
        }
    }

    // Overlay permission gives Android the exemption needed to start the
    // showWhenLocked card from a lock-screen notification action.
    fun requestOverlayOrEnable() {
        if (Settings.canDrawOverlays(context)) {
            vm.updateQuickAddEnabled(true)
        } else {
            runCatching {
                overlayPermissionLauncher.launch(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    ),
                )
            }.onFailure {
                vm.notify("Could not open the “Display over other apps” settings.")
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            requestOverlayOrEnable()
        } else {
            vm.notify("Notification permission was denied.")
        }
    }

    // One section open at a time keeps the page short; every old action stays
    // reachable with one tap.
    var expandedSection by rememberSaveable { mutableStateOf<String?>(null) }

    fun toggleSection(key: String) {
        expandedSection = if (expandedSection == key) null else key
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("⚙ Settings", color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Version ${AppInfo.VERSION} · data schema ${AppInfo.SCHEMA_VERSION}",
            color = Ui.TextLow,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(16.dp))

        SettingsSection(
            icon = "🔄",
            title = "App & updates",
            summary = "Check for updates and manage local data",
            expanded = expandedSection == "app",
            onToggle = { toggleSection("app") },
        ) {
            AppButton(
                "🔄 Check for updates",
                onClick = { vm.checkForUpdates() },
                container = Ui.PrimarySoft,
                modifier = Modifier.fillMaxWidth(),
                enabled = busy == null,
            )
            if (busy != null) {
                Text(
                    busy,
                    color = Ui.TextMid,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(12.dp))
            AppButton(
                "🧹 Clear all data",
                onClick = { vm.clearAllData() },
                container = Ui.Btn,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SettingsSection(
            icon = "💾",
            title = "Backup",
            summary = "Export or import all app data",
            expanded = expandedSection == "backup",
            onToggle = { toggleSection("backup") },
        ) {
            AppButton(
                "📤 Export backup",
                onClick = { showExport = true },
                container = Ui.Btn,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            AppButton(
                "📥 Import backup",
                onClick = { showImport = true },
                container = Ui.Btn,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SettingsSection(
            icon = "🔔",
            title = "Quick add",
            summary = if (vm.quickAddEnabled) "On · lock-screen shortcut" else "Off · lock-screen shortcut",
            expanded = expandedSection == "quickadd",
            onToggle = { toggleSection("quickadd") },
        ) {
            AppButton(
                if (vm.quickAddEnabled) {
                    "🔕 Disable quick-add notification"
                } else {
                    "🔔 Enable quick-add notification"
                },
                onClick = {
                    when {
                        vm.quickAddEnabled -> vm.updateQuickAddEnabled(false)
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) != PackageManager.PERMISSION_GRANTED -> {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        else -> requestOverlayOrEnable()
                    }
                },
                container = if (vm.quickAddEnabled) Ui.Btn else Ui.PrimarySoft,
                modifier = Modifier.fillMaxWidth(),
                textSize = 13,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "The notification shows the activity currently in progress and how long " +
                    "it has run. Tap “Add record” to pick a main/sub-label and save the " +
                    "current time without unlocking. Android also requires the “Display " +
                    "over other apps” permission so the card can open over the lock " +
                    "screen; IDEM does not run a floating bubble.",
                color = Ui.TextLow,
                fontSize = 11.sp,
            )
        }

        SettingsSection(
            icon = "📅",
            title = "Schedule",
            summary = "System calendar, .ics and .json import/export",
            expanded = expandedSection == "schedule",
            onToggle = { toggleSection("schedule") },
        ) {
            ScheduleSection(vm)
        }

        Spacer(Modifier.height(20.dp))
    }

    if (showExport) ExportDialog(vm) { showExport = false }
    if (showImport) ImportDialog(vm) { showImport = false }
}

/**
 * Collapsible settings group. Keeping long action lists folded makes the page
 * scannable; opening one section closes the previous one.
 */
@Composable
private fun SettingsSection(
    icon: String,
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Ui.Card)
            .border(1.dp, Ui.Border, RoundedCornerShape(18.dp)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { onToggle() }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(icon, fontSize = 20.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Ui.TextHi, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(summary, color = Ui.TextLow, fontSize = 11.sp)
            }
            Text(
                if (expanded) "▲" else "▼",
                color = Ui.TextMid,
                fontSize = 12.sp,
            )
        }
        if (expanded) {
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                content = content,
            )
        }
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun ScheduleSection(vm: SettingsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showJsonHelp by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) vm.importSystemCalendar() else vm.notify("Calendar permission was denied.")
    }

    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (text.isNullOrBlank()) {
                    vm.notify("Could not read the file.")
                } else {
                    vm.importScheduleText(text)
                }
            }
        }
    }

    fun share(text: String, mime: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Export schedule"))
    }

    fun importSystem() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            vm.importSystemCalendar()
        } else {
            permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    AppButton(
        "🔄 Import system calendar",
        onClick = { importSystem() },
        container = Ui.PrimarySoft,
        modifier = Modifier.fillMaxWidth(),
        textSize = 13,
    )
    Spacer(Modifier.height(10.dp))
    AppButton(
        "📥 Import schedule file (.ics / .json)",
        onClick = { fileLauncher.launch(arrayOf("*/*")) },
        container = Ui.Btn,
        modifier = Modifier.fillMaxWidth(),
        textSize = 13,
    )
    Spacer(Modifier.height(10.dp))
    AppButton(
        "📄 Native JSON format",
        onClick = { showJsonHelp = true },
        container = Ui.Btn,
        modifier = Modifier.fillMaxWidth(),
        textSize = 13,
    )
    Spacer(Modifier.height(10.dp))
    AppButton(
        "📤 Export schedule (.ics)",
        onClick = { share(vm.exportScheduleIcs(), "text/calendar") },
        container = Ui.Btn,
        modifier = Modifier.fillMaxWidth(),
        textSize = 13,
    )
    Spacer(Modifier.height(10.dp))
    AppButton(
        "📤 Export schedule (.json)",
        onClick = { share(vm.exportScheduleJson(), "application/json") },
        container = Ui.Btn,
        modifier = Modifier.fillMaxWidth(),
        textSize = 13,
    )
    Spacer(Modifier.height(10.dp))
    AppButton(
        "🧹 Clear schedule",
        onClick = { vm.clearSchedule() },
        container = Ui.Btn,
        modifier = Modifier.fillMaxWidth(),
        textSize = 13,
    )

    if (showJsonHelp) ScheduleJsonHelpDialog(vm) { showJsonHelp = false }
}

private val NATIVE_JSON_TEMPLATE = """
[
  {
    "mainName": "课程",
    "mainColor": "#3b82f6",
    "subName": "高等数学",
    "start": 1796601600000,
    "end": 1796607000000,
    "location": "教一楼 101",
    "remind": false
  }
]
""".trimIndent()

@Composable
private fun ScheduleJsonHelpDialog(vm: SettingsViewModel, onClose: () -> Unit) {
    val context = LocalContext.current

    Modal(onDismiss = onClose) {
        Text("📄 Native Schedule JSON", color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "A schedule file is a JSON array of events. Import it from Settings → Schedule. " +
                "`start` and `end` are epoch milliseconds; `end` must be later than `start`.",
            color = Ui.TextLow,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(14.dp))
                .background(Ui.Panel2)
                .padding(12.dp),
        ) {
            Text(
                NATIVE_JSON_TEMPLATE,
                color = Ui.TextMid,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "mainName = Week category · subName = event title · mainColor = #RRGGBB · " +
                "location and remind are optional. Import appends; clear the schedule first to avoid duplicates.",
            color = Ui.TextLow,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Full guide: docs/SCHEDULE_FORMAT.md",
            color = Ui.TextLow,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton("Copy template", onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("schedule", NATIVE_JSON_TEMPLATE))
                vm.notify("JSON template copied.")
            }, container = Ui.Primary, modifier = Modifier.weight(1f))
            AppButton("Close", onClick = onClose, container = Ui.Btn, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ExportDialog(vm: SettingsViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val json = remember { vm.exportBackup() }

    Modal(onDismiss = onClose) {
        Text("📤 Export Backup", color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("Your versioned backup JSON is ready. Copy it or share it.", color = Ui.TextLow, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(14.dp))
                .background(Ui.Panel2)
                .padding(12.dp),
        ) {
            Text(json, color = Ui.TextMid, fontSize = 11.sp)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton("Copy", onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("backup", json))
                vm.notify("Copied to clipboard.")
            }, container = Ui.Primary, modifier = Modifier.weight(1f))
            AppButton("Share", onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, json)
                }
                context.startActivity(Intent.createChooser(intent, "Export backup"))
            }, container = Ui.Btn, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        AppButton("Close", onClick = onClose, container = Ui.Btn, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ImportDialog(vm: SettingsViewModel, onClose: () -> Unit) {
    var text by remember { mutableStateOf("") }

    Modal(onDismiss = onClose) {
        Text("📥 Import Backup", color = Ui.TextHi, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(
            "Paste a previously exported JSON backup. Importing replaces all current data.",
            color = Ui.TextLow,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(10.dp))
        AppTextField(
            text,
            { text = it },
            Modifier.fillMaxWidth().height(160.dp),
            placeholder = "Paste JSON here…",
            singleLine = false,
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppButton("Import", onClick = {
                vm.confirmImportBackup(text) { onClose() }
            }, container = Ui.Primary, modifier = Modifier.weight(1f), bold = true)
            AppButton("Cancel", onClick = onClose, container = Ui.Btn, modifier = Modifier.weight(1f))
        }
    }
}
