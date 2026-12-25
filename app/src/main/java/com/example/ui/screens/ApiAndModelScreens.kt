package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.GeminiModelSpec
import com.example.core.ConnectionTestState
import com.example.core.UserPreferences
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

@Composable
fun ApiConfigScreen(
    prefs: UserPreferences,
    activeModelStatus: String,
    geminiTestState: ConnectionTestState,
    elevenLabsTestState: ConnectionTestState,
    initialGeminiKey: String,
    hasGeminiKey: Boolean,
    initialElevenLabsKey: String,
    hasElevenLabsKey: Boolean,
    discoveredModels: List<GeminiModelSpec>,
    discoveringModels: Boolean,
    onBack: () -> Unit,
    onSaveGeminiKey: (String) -> Unit,
    onTestGemini: (overrideKey: String?, modelId: String) -> Unit,
    onDiscoverModels: (overrideKey: String?) -> Unit,
    onSelectLiveModel: (String) -> Unit,
    onSelectCodeModel: (String) -> Unit,
    onSelectTtsModel: (String) -> Unit,
    onSaveElevenLabsKey: (String) -> Unit,
    onTestElevenLabs: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var geminiKeyInput by remember(initialGeminiKey) { mutableStateOf(initialGeminiKey) }
    var showGeminiKey by remember { mutableStateOf(false) }

    var elevenKeyInput by remember(initialElevenLabsKey) { mutableStateOf(initialElevenLabsKey) }
    var showElevenKey by remember { mutableStateOf(false) }

    val ttsModels = remember(discoveredModels) {
        val matches = discoveredModels.filter { it.isTtsCapable }
        if (matches.isNotEmpty()) matches else listOf(
            GeminiModelSpec(
                id = "gemini-2.5-flash-preview-tts",
                displayName = "Gemini 2.5 Flash TTS",
                description = "Default Google AI Studio voice synthesis model.",
                isTtsCapable = true
            ),
            GeminiModelSpec(
                id = "gemini-3.1-flash-tts-preview",
                displayName = "Gemini 3.1 Flash TTS",
                description = "Low-latency Gemini voice model (if enabled on your key).",
                isTtsCapable = true
            )
        )
    }

    val chatModels = remember(discoveredModels) {
        val matches = discoveredModels.filter { !it.isTtsCapable }
        if (matches.isNotEmpty()) matches else discoveredModels
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "API & Keys",
            subtitle = "Google AI Studio Gemini key & live models",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section 1: Google AI Studio Gemini API Key
            SectionLabel("Google AI Studio Gemini API Key")
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = NeonCyan
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Key,
                        contentDescription = null,
                        tint = if (hasGeminiKey) StatusOnline else NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Gemini API Key (Direct REST)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            activeModelStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    StatusPill(
                        label = if (hasGeminiKey) "Encrypted" else "Required",
                        color = if (hasGeminiKey) StatusOnline else StatusWarning
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "আপনার Google AI Studio থেকে তৈরি Gemini API Key এখানে বসান। এটি সরাসরি আপনার ফোনে Android Keystore AES-GCM দিয়ে নিরাপদে সংরক্ষিত থাকবে (কোনো Firebase নেই)।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = geminiKeyInput,
                    onValueChange = { geminiKeyInput = it },
                    label = { Text("Google AI Studio API Key") },
                    placeholder = { Text("AIzaSy...", color = TextMuted) },
                    singleLine = true,
                    visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_key_visibility),
                                tint = TextSecondary
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_key_input")
                )

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonButton(
                        text = "Save Key",
                        icon = Icons.Rounded.Save,
                        onClick = { onSaveGeminiKey(geminiKeyInput.trim()) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gemini_save_key_button")
                    )
                    NeonButton(
                        text = "Get API Key",
                        icon = Icons.Rounded.OpenInNew,
                        isSecondary = true,
                        onClick = { onOpenUrl("https://aistudio.google.com/apikey") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gemini_get_key_button")
                    )
                }

                Spacer(Modifier.height(10.dp))
                TestStatusRow(geminiTestState)
                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonButton(
                        text = if (geminiTestState is ConnectionTestState.Testing) "Testing..." else "Test Key",
                        icon = Icons.Rounded.WifiTethering,
                        isSecondary = true,
                        enabled = geminiTestState !is ConnectionTestState.Testing && (geminiKeyInput.isNotBlank() || hasGeminiKey),
                        onClick = { onTestGemini(geminiKeyInput.trim(), prefs.selectedModelId) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("api_test_gemini_button")
                    )
                    NeonButton(
                        text = if (discoveringModels) "Loading..." else "Discover Models",
                        icon = Icons.Rounded.Refresh,
                        isSecondary = true,
                        enabled = !discoveringModels && (geminiKeyInput.isNotBlank() || hasGeminiKey),
                        onClick = { onDiscoverModels(geminiKeyInput.trim()) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("api_discover_models_button")
                    )
                }
            }

            // Section 2: Gemini Model Routing (Live Chat, Code, TTS Voice)
            SectionLabel("Active Model Routing (${discoveredModels.size})")
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = ElectricBlue
            ) {
                Text(
                    "Live Companion Model (Chat & Vision)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                chatModels.take(8).forEach { spec ->
                    ModelRadioRow(
                        label = spec.displayName,
                        sublabel = spec.id,
                        selected = prefs.selectedModelId == spec.id,
                        onClick = { onSelectLiveModel(spec.id) }
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    "Gemini Voice (TTS) Model",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    "Used for Maya's real Gemini API voice instead of phone default TTS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(Modifier.height(6.dp))
                ttsModels.forEach { spec ->
                    ModelRadioRow(
                        label = spec.displayName,
                        sublabel = "${spec.id} • Gemini Audio Voice",
                        selected = prefs.geminiTtsModelId == spec.id,
                        onClick = { onSelectTtsModel(spec.id) }
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    "Code & Reasoning Model",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                chatModels.take(6).forEach { spec ->
                    ModelRadioRow(
                        label = spec.displayName,
                        sublabel = spec.id,
                        selected = prefs.codeModelId == spec.id,
                        onClick = { onSelectCodeModel(spec.id) }
                    )
                }
            }

            // Section 3: ElevenLabs Optional Secondary Voice API
            SectionLabel("ElevenLabs Voice API (Optional)")
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = NeonViolet
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = NeonViolet,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "ElevenLabs API Key",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        label = if (hasElevenLabsKey) "Encrypted" else "Optional",
                        color = if (hasElevenLabsKey) StatusOnline else StatusWarning
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Optional alternative voice engine. By default Maya speaks directly with Gemini API Voice.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = elevenKeyInput,
                    onValueChange = { elevenKeyInput = it },
                    label = { Text("xi-api-key") },
                    placeholder = { Text("sk_...", color = TextMuted) },
                    singleLine = true,
                    visualTransformation = if (showElevenKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showElevenKey = !showElevenKey }) {
                            Icon(
                                imageVector = if (showElevenKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_key_visibility),
                                tint = TextSecondary
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonViolet,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("elevenlabs_key_input")
                )

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonButton(
                        text = "Save Key",
                        icon = Icons.Rounded.Save,
                        onClick = { onSaveElevenLabsKey(elevenKeyInput.trim()) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("elevenlabs_save_button")
                    )
                    NeonButton(
                        text = "Get Key",
                        icon = Icons.Rounded.OpenInNew,
                        isSecondary = true,
                        onClick = { onOpenUrl("https://elevenlabs.io/app/settings/api-keys") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                TestStatusRow(elevenLabsTestState)
                Spacer(Modifier.height(8.dp))
                NeonButton(
                    text = if (elevenLabsTestState is ConnectionTestState.Testing) "Testing..." else "Test ElevenLabs & Load Voices",
                    icon = Icons.Rounded.WifiTethering,
                    isSecondary = true,
                    enabled = elevenLabsTestState !is ConnectionTestState.Testing && (elevenKeyInput.isNotBlank() || hasElevenLabsKey),
                    onClick = { onTestElevenLabs(elevenKeyInput.trim()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("elevenlabs_test_button")
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun ModelManagerScreen(
    prefs: UserPreferences,
    hasGeminiKey: Boolean,
    discoveredModels: List<GeminiModelSpec>,
    discoveringModels: Boolean,
    geminiTestState: ConnectionTestState,
    onBack: () -> Unit,
    onDiscoverModels: () -> Unit,
    onSelectModel: (String) -> Unit,
    onSelectTtsModel: (String) -> Unit,
    onToggleFailover: (Boolean) -> Unit,
    onTestModel: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "AI Model Manager",
            subtitle = "Google AI Studio model discovery & TTS voice",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeonButton(
                text = if (discoveringModels) "Discovering Models..." else "Refresh Models from Google AI Studio",
                icon = Icons.Rounded.Refresh,
                enabled = hasGeminiKey && !discoveringModels,
                onClick = onDiscoverModels,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("model_manager_refresh_button")
            )

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = NeonCyan
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Automatic TTS Model Fallback",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            "Automatically tries gemini-2.5-flash-preview-tts or gemini-3.1-flash-tts-preview if a voice model returns 404.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = prefs.autoFailover,
                        onCheckedChange = onToggleFailover,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeonCyan,
                            checkedTrackColor = NeonCyan.copy(alpha = 0.35f)
                        )
                    )
                }
            }

            TestStatusRow(geminiTestState)

            discoveredModels.forEach { spec ->
                val activeChat = prefs.selectedModelId == spec.id
                val activeTts = prefs.geminiTtsModelId == spec.id
                val accent = when {
                    activeChat || activeTts -> NeonCyan
                    spec.isTtsCapable -> NeonViolet
                    else -> ElectricBlue
                }
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = accent,
                    onClick = {
                        if (spec.isTtsCapable) onSelectTtsModel(spec.id) else onSelectModel(spec.id)
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (spec.isTtsCapable) Icons.Rounded.RecordVoiceOver else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (activeChat || activeTts) NeonCyan else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(spec.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(spec.id, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                        when {
                            activeTts && spec.isTtsCapable -> StatusPill("Active TTS", StatusOnline)
                            activeChat -> StatusPill("Active Chat", StatusOnline)
                            spec.isTtsCapable -> StatusPill("Voice TTS", NeonViolet)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(spec.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(10.dp))
                    NeonButton(
                        text = if (spec.isTtsCapable) {
                            if (activeTts) "Selected Voice Model" else "Use for Gemini Voice"
                        } else {
                            if (activeChat) "Test Active Model" else "Use & Test Model"
                        },
                        isSecondary = !(activeChat || activeTts),
                        onClick = {
                            if (spec.isTtsCapable) {
                                onSelectTtsModel(spec.id)
                            } else {
                                onSelectModel(spec.id)
                                onTestModel(spec.id)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ModelRadioRow(
    label: String,
    sublabel: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(shape)
            .background(if (selected) NeonCyan.copy(alpha = 0.14f) else GlassSurface.copy(alpha = 0.4f))
            .border(1.dp, if (selected) NeonCyan.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(sublabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = NeonCyan, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun TestStatusRow(state: ConnectionTestState) {
    when (state) {
        ConnectionTestState.Idle -> Unit
        ConnectionTestState.Testing -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = NeonCyan, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Checking Google AI Studio API...", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
            }
        }
        is ConnectionTestState.Success -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusOnline, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(state.message, style = MaterialTheme.typography.bodySmall, color = StatusOnline)
            }
        }
        is ConnectionTestState.Failed -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(state.error, style = MaterialTheme.typography.bodySmall, color = StatusError)
            }
        }
    }
}
