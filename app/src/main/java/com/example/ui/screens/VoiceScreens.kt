package com.example.ui.screens

import android.speech.tts.Voice
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ai.GeminiModelRegistry
import com.example.core.ElevenLabsVoice
import com.example.core.LanguageMode
import com.example.core.LipSyncFrame
import com.example.core.MayaEmotion
import com.example.core.MayaState
import com.example.core.UserPreferences
import com.example.core.VoiceProvider
import com.example.ui.avatar.MayaAvatarView
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaScreenTopBar
import com.example.ui.components.NeonButton
import com.example.ui.components.SectionLabel
import com.example.ui.components.StatusPill
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun VoiceConversationScreen(
    mayaState: MayaState,
    emotion: MayaEmotion,
    lipSyncFrame: LipSyncFrame,
    waveformBars: List<Float>,
    subtitleText: String,
    isPaused: Boolean,
    prefs: UserPreferences,
    providerLabel: String,
    onBack: () -> Unit,
    onMicClick: () -> Unit,
    onInterruptClick: () -> Unit,
    onPauseResumeClick: () -> Unit,
    onSelectEmotionPreview: (MayaEmotion) -> Unit,
    onToggleContinuous: (Boolean) -> Unit,
    onTestLipSync: () -> Unit
) {
    val audioEnergy = waveformBars.average().toFloat().coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "Voice Studio",
            subtitle = "$providerLabel • Viseme: ${lipSyncFrame.viseme.name}",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MayaAvatarView(
                mayaState = mayaState,
                emotion = emotion,
                lipSync = lipSyncFrame,
                audioEnergy = audioEnergy,
                renderMode = prefs.avatarRenderMode,
                reducedMotion = prefs.reducedMotion,
                modifier = Modifier.fillMaxWidth(0.76f)
            )

            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonCyan) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                AudioWaveformVisualizer(bars = waveformBars, mayaState = mayaState)
            }

            // Live Emotion Expression Preview Strip
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionLabel("Facial Expressions")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MayaEmotion.entries.forEach { emo ->
                        val selected = emotion == emo
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) NeonViolet.copy(alpha = 0.28f) else GlassSurface.copy(alpha = 0.7f))
                                .border(1.dp, if (selected) NeonViolet else Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                                .clickable { onSelectEmotionPreview(emo) }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emo.label, style = MaterialTheme.typography.labelLarge, color = if (selected) NeonCyan else TextSecondary)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonButton(
                    text = if (mayaState == MayaState.LISTENING) "Stop Mic" else "Speak",
                    icon = if (mayaState == MayaState.LISTENING) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    onClick = onMicClick,
                    modifier = Modifier.weight(1f).testTag("voice_studio_mic_button")
                )
                NeonButton(
                    text = "Test Lip-Sync",
                    icon = Icons.Rounded.RecordVoiceOver,
                    isSecondary = true,
                    onClick = onTestLipSync,
                    modifier = Modifier.weight(1f).testTag("voice_studio_test_lipsync")
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonButton(
                    text = if (isPaused) "Resume" else "Pause",
                    icon = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    isSecondary = true,
                    enabled = mayaState == MayaState.SPEAKING,
                    onClick = onPauseResumeClick,
                    modifier = Modifier.weight(1f)
                )
                NeonButton(
                    text = "Interrupt",
                    icon = Icons.Rounded.Stop,
                    isSecondary = true,
                    onClick = onInterruptClick,
                    modifier = Modifier.weight(1f)
                )
            }

            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricBlue) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Continuous Conversation", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Auto-resume listening after Maya finishes speaking while app is open.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(
                        checked = prefs.continuousConversation,
                        onCheckedChange = onToggleContinuous,
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan, checkedTrackColor = NeonCyan.copy(alpha = 0.35f))
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun VoiceEngineScreen(
    prefs: UserPreferences,
    hasGeminiKey: Boolean,
    hasElevenLabsKey: Boolean,
    lastStatusNote: String,
    onBack: () -> Unit,
    onSelectProvider: (VoiceProvider) -> Unit,
    onSelectGeminiVoice: (String) -> Unit,
    onSelectLanguage: (LanguageMode) -> Unit,
    onChangeSpeed: (Float) -> Unit,
    onChangePitch: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onOpenApiKeys: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "Voice Engine",
            subtitle = "Real Gemini API Voice & bilingual speech",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!hasGeminiKey && prefs.voiceProvider == VoiceProvider.GEMINI_TTS) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = StatusWarning,
                    onClick = onOpenApiKeys
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gemini API Key Missing", style = MaterialTheme.typography.titleMedium, color = StatusWarning)
                            Text(
                                "Google AI Studio API Key ছাড়া জেমিনি ভয়েস চালু হবে না। এখানে ট্যাপ করে কী বসান।",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        StatusPill("Add Key", StatusWarning)
                    }
                }
            }

            SectionLabel("Voice Provider")
            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonCyan) {
                VoiceProvider.entries.forEach { provider ->
                    val selected = prefs.voiceProvider == provider
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) NeonCyan.copy(alpha = 0.14f) else Color.Transparent)
                            .border(1.dp, if (selected) NeonCyan.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                            .clickable { onSelectProvider(provider) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(provider.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            when (provider) {
                                VoiceProvider.GEMINI_TTS -> Text(
                                    if (hasGeminiKey) "Natural 24kHz PCM voice from ${prefs.geminiTtsModelId} (${prefs.geminiVoiceName}) • live RMS lip-sync"
                                    else "Requires Google AI Studio Gemini API Key • real Bengali & English voice",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasGeminiKey) StatusOnline else StatusWarning
                                )
                                VoiceProvider.ELEVENLABS -> Text(
                                    if (hasElevenLabsKey) "Encrypted ElevenLabs key ready • multilingual v2"
                                    else "Optional API — add xi-api-key in API & Keys",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasElevenLabsKey) StatusOnline else TextMuted
                                )
                                VoiceProvider.ANDROID_TTS -> Text(
                                    "Phone built-in default TTS (manual backup only)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                        if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = NeonCyan)
                    }
                }
            }

            if (prefs.voiceProvider == VoiceProvider.GEMINI_TTS) {
                SectionLabel("Gemini Prebuilt Voice (${prefs.geminiVoiceName})")
                GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonViolet) {
                    Text(
                        "ফোনের ডিফল্ট ভয়েস নয় — সরাসরি Google AI Studio জেমিনি অডিও ভয়েস বেছে নিন:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GeminiModelRegistry.prebuiltVoices.forEach { opt ->
                            val active = prefs.geminiVoiceName.equals(opt.voiceName, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) NeonCyan.copy(alpha = 0.22f) else GlassSurface.copy(alpha = 0.6f))
                                    .border(
                                        1.dp,
                                        if (active) NeonCyan else Color.White.copy(alpha = 0.12f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectGeminiVoice(opt.voiceName) }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    opt.voiceName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) NeonCyan else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            SectionLabel("Language Mode")
            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonViolet) {
                LanguageMode.entries.forEach { mode ->
                    val selected = prefs.languageMode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) NeonViolet.copy(alpha = 0.18f) else Color.Transparent)
                            .border(1.dp, if (selected) NeonViolet.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                            .clickable { onSelectLanguage(mode) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(mode.label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, modifier = Modifier.weight(1f))
                        if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = NeonCyan)
                    }
                }
            }

            SectionLabel("Backup Android TTS Tuning")
            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricBlue) {
                Text("Speed: ${"%.2f".format(prefs.ttsSpeed)}x", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Slider(
                    value = prefs.ttsSpeed,
                    onValueChange = onChangeSpeed,
                    valueRange = 0.7f..1.6f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                )
                Spacer(Modifier.height(6.dp))
                Text("Pitch: ${"%.2f".format(prefs.ttsPitch)}x", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Slider(
                    value = prefs.ttsPitch,
                    onValueChange = onChangePitch,
                    valueRange = 0.7f..1.4f,
                    colors = SliderDefaults.colors(thumbColor = NeonViolet, activeTrackColor = NeonViolet)
                )
            }

            if (lastStatusNote.isNotBlank()) {
                GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonViolet, contentPadding = 12.dp) {
                    Text(lastStatusNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            NeonButton(
                text = "Preview Selected Voice",
                icon = Icons.Rounded.GraphicEq,
                onClick = onTestVoice,
                modifier = Modifier.fillMaxWidth().testTag("voice_engine_preview_button")
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun VoicePackScreen(
    prefs: UserPreferences,
    androidVoices: List<Voice>,
    elevenLabsVoices: List<ElevenLabsVoice>,
    onBack: () -> Unit,
    onSelectGeminiVoice: (String) -> Unit,
    onSelectAndroidVoice: (String) -> Unit,
    onSelectElevenLabsVoice: (String) -> Unit,
    onPreviewVoice: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
    ) {
        MayaScreenTopBar(
            title = "Voice Pack",
            subtitle = "Gemini API voices (default) & extras",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeonButton(
                text = "Test Selected Voice",
                icon = Icons.Rounded.PlayArrow,
                onClick = onPreviewVoice,
                modifier = Modifier.fillMaxWidth()
            )

            SectionLabel("Gemini API Voices (${GeminiModelRegistry.prebuiltVoices.size})")
            GeminiModelRegistry.prebuiltVoices.forEach { voice ->
                val active = prefs.voiceProvider == VoiceProvider.GEMINI_TTS &&
                    prefs.geminiVoiceName.equals(voice.voiceName, ignoreCase = true)
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = if (active) NeonCyan else NeonViolet,
                    onClick = { onSelectGeminiVoice(voice.voiceName) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(voice.voiceName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${voice.style} • ${voice.tone}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        if (active) StatusPill("Active", StatusOnline)
                    }
                }
            }

            SectionLabel("ElevenLabs Voices (${elevenLabsVoices.size})")
            if (elevenLabsVoices.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonViolet) {
                    Text(
                        "Optional: add your ElevenLabs API key in API & Keys and tap 'Test ElevenLabs & Load Voices'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            } else {
                elevenLabsVoices.forEach { v ->
                    val active = prefs.voiceProvider == VoiceProvider.ELEVENLABS && prefs.elevenLabsVoiceId == v.voiceId
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = if (active) NeonCyan else NeonViolet,
                        onClick = { onSelectElevenLabsVoice(v.voiceId) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(v.category, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            if (active) StatusPill("Selected", StatusOnline)
                        }
                    }
                }
            }

            SectionLabel("Phone Default TTS Backup (${androidVoices.size})")
            if (androidVoices.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricBlue) {
                    Text(
                        "Backup only. Maya prefers Gemini API Voice for natural Bengali & English speech.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            } else {
                androidVoices.take(15).forEach { voice ->
                    val active = prefs.voiceProvider == VoiceProvider.ANDROID_TTS && prefs.androidVoiceName == voice.name
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = if (active) NeonCyan else ElectricBlue,
                        onClick = { onSelectAndroidVoice(voice.name) },
                        contentPadding = 12.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(voice.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("${voice.locale.displayName} • Quality ${voice.quality}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            if (active) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = NeonCyan, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
