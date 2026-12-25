package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AvatarRenderMode
import com.example.core.LanguageMode
import com.example.core.MayaScreen
import com.example.core.UserPreferences
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaScreenTopBar
import com.example.ui.components.NeonButton
import com.example.ui.components.SectionLabel
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PermissionsScreen(
    bgServiceRunning: Boolean,
    speechRecognizerAvailable: Boolean,
    onBack: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val context = LocalContext.current
    var micGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var camGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { micGranted = it }
    val camLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { camGranted = it }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifGranted = it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "Permissions",
            subtitle = "Transparent privacy & access dashboard",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PermissionRowCard(
                title = "Microphone",
                description = "Required for natural Bengali & English voice conversations. Never activated secretly.",
                icon = Icons.Rounded.Mic,
                granted = micGranted,
                onRequest = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            )
            PermissionRowCard(
                title = "Camera",
                description = "Used only when you open Camera Vision to inspect objects or documents.",
                icon = Icons.Rounded.CameraAlt,
                granted = camGranted,
                onRequest = { camLauncher.launch(Manifest.permission.CAMERA) }
            )
            PermissionRowCard(
                title = "Notifications",
                description = "Displays persistent status when you enable Background Assistant Mode.",
                icon = Icons.Rounded.Notifications,
                granted = notifGranted,
                onRequest = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricBlue) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("SpeechRecognizer Service", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                    StatusPill(if (speechRecognizerAvailable) "Available" else "Missing", if (speechRecognizerAvailable) StatusOnline else StatusWarning)
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Background Service", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                    StatusPill(if (bgServiceRunning) "Active" else "Idle", if (bgServiceRunning) StatusOnline else TextSecondary)
                }
            }
            NeonButton(
                text = "Open Android App Settings",
                icon = Icons.Rounded.Settings,
                isSecondary = true,
                onClick = onOpenAppSettings,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PermissionRowCard(
    title: String,
    description: String,
    icon: ImageVector,
    granted: Boolean,
    onRequest: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = if (granted) StatusOnline else StatusWarning
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = if (granted) StatusOnline else StatusWarning, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(if (granted) "Allowed" else "Needed", if (granted) StatusOnline else StatusWarning)
        }
        if (!granted) {
            Spacer(Modifier.height(10.dp))
            NeonButton(text = "Grant $title", onClick = onRequest, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun ProfileScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onUpdateName: (String) -> Unit,
    onUpdateLanguage: (LanguageMode) -> Unit
) {
    var nameInput by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_maya_portrait) else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "Profile",
            subtitle = "Personalize your companion identity",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_maya_portrait,
                contentDescription = "Maya portrait",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .border(2.dp, Brush.linearGradient(listOf(NeonCyan, NeonViolet)), CircleShape)
            )
            Text("Maya AI • Companion", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)

            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonCyan) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("What should Maya call you?") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                NeonButton(
                    text = "Save Profile",
                    icon = Icons.Rounded.Save,
                    onClick = { onUpdateName(nameInput.trim()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonViolet) {
                Text("Default Conversation Language", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                LanguageMode.entries.forEach { lang ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(lang.label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onUpdateLanguage(lang) }) {
                            Text(if (prefs.languageMode == lang) "Active" else "Select", color = if (prefs.languageMode == lang) StatusOnline else NeonCyan)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun PreferencesScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onChangeAvatarMode: (AvatarRenderMode) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onToggleContinuous: (Boolean) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "Preferences",
            subtitle = "Avatar visuals, motion & battery",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionLabel("Avatar Mode")
            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonCyan) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AvatarRenderMode.entries.forEach { mode ->
                        NeonButton(
                            text = mode.label,
                            isSecondary = prefs.avatarRenderMode != mode,
                            onClick = { onChangeAvatarMode(mode) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            SectionLabel("Behavior & Performance")
            ToggleCard("Auto-Speak Replies", "Read Gemini responses aloud with synchronized lip motion.", prefs.autoSpeakResponses, onToggleAutoSpeak)
            ToggleCard("Continuous Voice Loop", "Listen again automatically after Maya finishes speaking.", prefs.continuousConversation, onToggleContinuous)
            ToggleCard("Reduced Motion", "Softens background drift and orbital rotation speed.", prefs.reducedMotion, onToggleReducedMotion)
            ToggleCard("Battery Saver Visuals", "Disables ambient floating particles to save GPU/battery.", prefs.batterySaver, onToggleBatterySaver)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun AssistantSettingsScreen(
    onBack: () -> Unit,
    onNavigate: (MayaScreen) -> Unit,
    onClearAllData: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "Assistant Settings",
            subtitle = "Control every Maya subsystem",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SettingsLinkCard("API & Keys", "Google AI Studio Gemini API Key & ElevenLabs key", Icons.Rounded.Key) { onNavigate(MayaScreen.API_KEY) }
            SettingsLinkCard("AI Model Manager", "Live Gemini model discovery & TTS voice model", Icons.Rounded.AutoAwesome) { onNavigate(MayaScreen.AI_MODEL) }
            SettingsLinkCard("Voice Engine", "Gemini API natural voice, language & backup TTS", Icons.Rounded.GraphicEq) { onNavigate(MayaScreen.VOICE_ENGINE) }
            SettingsLinkCard("Preferences", "Avatar mode, reduced motion & battery saver", Icons.Rounded.Tune) { onNavigate(MayaScreen.PREFERENCES) }
            SettingsLinkCard("Permissions", "Microphone, camera, notifications & privacy status", Icons.Rounded.Security) { onNavigate(MayaScreen.PERMISSIONS) }

            Spacer(Modifier.height(8.dp))
            NeonButton(
                text = "Clear All Local Memory & History",
                icon = Icons.Rounded.DeleteForever,
                isSecondary = true,
                onClick = { confirmClear = true },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all Maya memories?") },
            text = { Text("This deletes all saved Room conversations, memories, and task logs from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearAllData()
                    confirmClear = false
                }) { Text("Clear All", color = StatusError) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonViolet) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan, checkedTrackColor = NeonCyan.copy(alpha = 0.35f))
            )
        }
    }
}

@Composable
private fun SettingsLinkCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricBlue, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}
