package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.PendingAgentAction
import com.example.data.MemoryEntity
import com.example.data.RoutineEntity
import com.example.data.TaskRecordEntity
import com.example.device.InstalledAppInfo
import com.example.service.MayaAssistantService
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaScreenTopBar
import com.example.ui.components.NeonButton
import com.example.ui.components.SectionLabel
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AutomationScreen(
    routines: List<RoutineEntity>,
    bgServiceRunning: Boolean,
    bgServicePaused: Boolean,
    onBack: () -> Unit,
    onToggleBgService: (Boolean) -> Unit,
    onSaveRoutine: (String, String, String) -> Unit,
    onRunRoutine: (RoutineEntity) -> Unit,
    onDeleteRoutine: (Long) -> Unit
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "Automation",
            subtitle = "Background service & WorkManager routines",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add routine", tint = NeonCyan)
                }
            }
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionLabel("Background Assistant Service")
            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = if (bgServiceRunning) StatusOnline else NeonCyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Foreground Companion Mode", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Explicitly shows a persistent notification when active. Never records silently.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    StatusPill(
                        label = when {
                            !bgServiceRunning -> "Stopped"
                            bgServicePaused -> "Paused"
                            else -> "Active"
                        },
                        color = when {
                            !bgServiceRunning -> TextMuted
                            bgServicePaused -> StatusWarning
                            else -> StatusOnline
                        }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonButton(
                        text = if (bgServiceRunning) "Stop" else "Start Service",
                        icon = if (bgServiceRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        onClick = { onToggleBgService(!bgServiceRunning) },
                        modifier = Modifier.weight(1f)
                    )
                    if (bgServiceRunning) {
                        NeonButton(
                            text = if (bgServicePaused) "Resume" else "Pause",
                            icon = if (bgServicePaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            isSecondary = true,
                            onClick = { MayaAssistantService.togglePause(context) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            SectionLabel("Custom Routines (${routines.size})")
            if (routines.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonViolet) {
                    Text(
                        "Create routines to schedule battery-aware WorkManager background tasks logged to Task History.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    NeonButton(
                        text = "Create First Routine",
                        icon = Icons.Rounded.Bolt,
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                routines.forEach { routine ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricBlue) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(routine.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(routine.instruction, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(routine.scheduleLabel, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            }
                            IconButton(onClick = { onRunRoutine(routine) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Run routine", tint = StatusOnline)
                            }
                            IconButton(onClick = { onDeleteRoutine(routine.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete routine", tint = TextSecondary)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var instruction by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Routine") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine Name") })
                    OutlinedTextField(value = instruction, onValueChange = { instruction = it }, label = { Text("Task Instruction") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveRoutine(name, instruction, "WorkManager (Battery-aware)")
                    showCreateDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun TaskHistoryScreen(
    tasks: List<TaskRecordEntity>,
    onBack: () -> Unit,
    onClearAll: () -> Unit
) {
    val fmt = remember { SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "Task History",
            subtitle = "${tasks.size} verified tool logs",
            onBack = onBack,
            trailing = {
                if (tasks.isNotEmpty()) {
                    IconButton(onClick = onClearAll) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear history", tint = StatusError)
                    }
                }
            }
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (tasks.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No executed actions yet. Ask Maya to open settings, set an alarm, or analyze an image.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            } else {
                tasks.forEach { t ->
                    val statusColor = when (t.status) {
                        "SUCCESS" -> StatusOnline
                        "FAILED" -> StatusError
                        "CANCELLED" -> StatusWarning
                        else -> NeonCyan
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = statusColor, contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(t.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            StatusPill(t.status, statusColor)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(t.resultSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("${t.toolName} • ${fmt.format(Date(t.timestamp))}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun ConnectedToolsScreen(
    installedApps: List<InstalledAppInfo>,
    onBack: () -> Unit,
    onRunTool: (PendingAgentAction) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit
) {
    val quickTools = listOf(
        Triple("Wi-Fi", Icons.Rounded.Wifi, "open_settings_wifi"),
        Triple("Bluetooth", Icons.Rounded.Bluetooth, "open_settings_bluetooth"),
        Triple("Location", Icons.Rounded.LocationOn, "open_settings_location"),
        Triple("Display", Icons.Rounded.Brightness6, "open_settings_display"),
        Triple("Sound", Icons.Rounded.VolumeUp, "open_settings_sound"),
        Triple("Alerts", Icons.Rounded.Notifications, "open_settings_notifications"),
        Triple("Access", Icons.Rounded.Accessibility, "open_settings_accessibility"),
        Triple("Dialer", Icons.Rounded.Call, "prepare_call"),
        Triple("SMS", Icons.Rounded.Sms, "prepare_sms"),
        Triple("Email", Icons.Rounded.Email, "prepare_email"),
        Triple("Alarm", Icons.Rounded.Alarm, "set_alarm")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "Connected Tools",
            subtitle = "Permission-safe Android intents",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionLabel("Device Settings & Communication")
            quickTools.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { (label, icon, tool) ->
                        ToolTile(
                            label = label,
                            icon = icon,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onRunTool(
                                    PendingAgentAction(
                                        toolName = tool,
                                        displayTitle = label,
                                        description = "Open $label",
                                        parameters = emptyMap(),
                                        requiresConfirmation = false
                                    )
                                )
                            }
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            SectionLabel("Installed Apps (${installedApps.size})")
            if (installedApps.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No launchable apps detected.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            } else {
                installedApps.take(24).forEach { app ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onLaunchApp(app) },
                        accentColor = ElectricBlue,
                        contentPadding = 12.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Icon(Icons.Rounded.Launch, contentDescription = "Launch ${app.label}", tint = NeonCyan, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ToolTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(76.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(GlassSurface.copy(alpha = 0.72f))
            .border(1.dp, NeonCyan.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = NeonCyan, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
    }
}

@Composable
fun MemoryCenterScreen(
    memories: List<MemoryEntity>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onBack: () -> Unit,
    onSaveMemory: (category: String, title: String, content: String, id: Long) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onExportJson: suspend () -> String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editingMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "Memory Center",
            subtitle = "${memories.size} approved items in Room DB",
            onBack = onBack,
            trailing = {
                IconButton(onClick = {
                    scope.launch {
                        val json = onExportJson()
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "Maya AI Memory Export")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(share, "Export Maya Memory JSON"))
                    }
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Export memory JSON", tint = NeonCyan)
                }
                IconButton(onClick = {
                    editingMemory = null
                    showEditor = true
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add memory", tint = NeonCyan)
                }
            }
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search notes, preferences, commands...", color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("memory_search_input")
            )

            if (memories.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonViolet) {
                    Text(
                        "Maya remembers only what you approve. Tap + to add notes, preferences, or frequently used commands.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                memories.forEach { m ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonViolet, contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(m.category, NeonCyan)
                            Spacer(Modifier.width(8.dp))
                            Text(m.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                editingMemory = m
                                showEditor = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit memory", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteMemory(m.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = StatusError, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(m.content, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showEditor) {
        var title by remember(editingMemory) { mutableStateOf(editingMemory?.title.orEmpty()) }
        var content by remember(editingMemory) { mutableStateOf(editingMemory?.content.orEmpty()) }
        var category by remember(editingMemory) { mutableStateOf(editingMemory?.category ?: "Note") }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editingMemory == null) "Add Memory" else "Edit Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Note", "Preference", "Command").forEach { cat ->
                            val selected = category == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) NeonCyan.copy(alpha = 0.25f) else Color.Transparent)
                                    .border(1.dp, if (selected) NeonCyan else TextMuted, RoundedCornerShape(10.dp))
                                    .clickable { category = cat }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(cat, style = MaterialTheme.typography.labelSmall, color = if (selected) NeonCyan else TextSecondary)
                            }
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Details") }, minLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveMemory(category, title, content, editingMemory?.id ?: 0L)
                    showEditor = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditor = false }) { Text("Cancel") }
            }
        )
    }
}
