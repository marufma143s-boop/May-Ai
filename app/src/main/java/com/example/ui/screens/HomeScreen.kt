package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AvatarRenderMode
import com.example.core.LipSyncFrame
import com.example.core.MayaEmotion
import com.example.core.MayaScreen
import com.example.core.MayaState
import com.example.core.WeatherSnapshot
import com.example.ui.avatar.MayaAvatarView
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-bleed cozy purple-neon anime companion HomeScreen inspired directly by the user's screenshot.
 *
 * Layout:
 * - Full-screen cozy bedroom scene with full-body Maya standing center (toggles to Live Lip-Sync Rig / Holo Portrait).
 * - Top bar: circular cyan Menu button | glowing waveform + "Maya" + "আপনার কণ্ঠ, আমার জগৎ" | circular cyan Swap button.
 * - Floating translucent glass weather & live Bengali clock card over lower third.
 * - Compact 3-pill row: UNMUTE/MUTE | SLEEP/WAKE | STOP.
 * - Curved dark bottom dock arch: Camera | Hero Mic Orb | Chat + Bengali state caption underneath.
 */
@Composable
fun HomeScreen(
    mayaState: MayaState,
    emotion: MayaEmotion,
    lipSyncFrame: LipSyncFrame,
    waveformBars: List<Float>,
    subtitleText: String,
    weather: WeatherSnapshot,
    isMuted: Boolean,
    isSleeping: Boolean,
    hasGeminiKey: Boolean,
    avatarMode: AvatarRenderMode,
    reducedMotion: Boolean,
    onOpenDrawer: () -> Unit,
    onCycleAvatarMode: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSleep: () -> Unit,
    onStopClick: () -> Unit,
    onMicClick: () -> Unit,
    onNavigate: (MayaScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val audioEnergy = waveformBars.average().toFloat().coerceIn(0f, 1f)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_maya_room_companion)
    } else null

    val infinite = rememberInfiniteTransition(label = "room_anim")
    val breathScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = if (reducedMotion || isSleeping) 1.0f else 1.02f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
        label = "breath_scale"
    )
    val micPulse by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = if (mayaState == MayaState.LISTENING) 1.1f else 1.0f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "mic_pulse"
    )

    // Real live clock & date updating every 30s
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(30_000L)
        }
    }
    val timeText = remember(now) {
        val raw = SimpleDateFormat("hh:mm a", Locale.US).format(now)
        toBengaliDigits(raw)
    }
    val dateText = remember(now) {
        val bnDay = SimpleDateFormat("EEE", Locale.forLanguageTag("bn-BD")).format(now)
        val bnDate = SimpleDateFormat("MMM d", Locale.forLanguageTag("bn-BD")).format(now)
        "$bnDay, $bnDate"
    }

    Box(modifier = modifier.fillMaxSize()) {
        // === FULL-BLEED CHARACTER BACKGROUND ===
        when (avatarMode) {
            AvatarRenderMode.ROOM_COMPANION -> {
                AsyncImage(
                    model = R.drawable.img_maya_room_companion,
                    contentDescription = stringResource(R.string.cd_avatar),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(breathScale)
                        .testTag("maya_room_companion_image")
                )
            }
            AvatarRenderMode.LIVE_RIG, AvatarRenderMode.HOLO_PORTRAIT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0A0620), Color(0xFF140B36), Color(0xFF060818))
                            )
                        )
                        .padding(top = 80.dp, bottom = 190.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MayaAvatarView(
                        mayaState = mayaState,
                        emotion = emotion,
                        lipSync = lipSyncFrame,
                        audioEnergy = audioEnergy,
                        renderMode = avatarMode,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.fillMaxWidth(0.92f)
                    )
                }
            }
        }

        // Subtle top & bottom gradient scrims for crisp text readability without hiding Maya!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xAA0A061C), Color(0x440A061C), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xBB09071A), Color(0xEE050612))
                    )
                )
        )

        // Subtle sleep dimming overlay
        if (isSleeping) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0x7704030D)))
        }

        // === TOP HEADER (EXACTLY MATCHING SCREENSHOT) ===
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left circular cyan Menu button
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color(0xAA0D132B))
                    .border(1.4.dp, NeonCyan.copy(alpha = 0.72f), CircleShape)
                    .testTag("home_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = stringResource(R.string.cd_open_menu),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Center glowing mini waveform + "Maya" + "আপনার কণ্ঠ, আমার জগৎ"
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    HeaderMiniWaveform(
                        bars = waveformBars,
                        active = mayaState == MayaState.SPEAKING || mayaState == MayaState.LISTENING
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Maya",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                }
                Text(
                    text = "আপনার কণ্ঠ, আমার জগৎ",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = TextPrimary.copy(alpha = 0.88f)
                )
            }

            // Right circular cyan Swap Mode button
            IconButton(
                onClick = onCycleAvatarMode,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color(0xAA0D132B))
                    .border(1.4.dp, NeonCyan.copy(alpha = 0.72f), CircleShape)
                    .testTag("home_swap_mode_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.cd_toggle_avatar_mode),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Live API key reminder chip only if key isn't set yet
        AnimatedVisibility(
            visible = !hasGeminiKey,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 86.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xCC1E103B))
                    .border(1.dp, NeonViolet.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
                    .clickable { onNavigate(MayaScreen.API_KEY) }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("home_add_key_chip")
            ) {
                Text(
                    text = "Tap to add Google AI Studio Gemini API Key",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan
                )
            }
        }

        // Active speech subtitle pill (shown smoothly when talking/thinking)
        AnimatedVisibility(
            visible = mayaState == MayaState.SPEAKING || mayaState == MayaState.THINKING || mayaState == MayaState.ERROR,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 18.dp, end = 18.dp, bottom = 248.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xC80A1026))
                    .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // === BOTTOM STACK MATCHING SCREENSHOT ===
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Floating Glass Weather & Live Bengali Clock Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0x99121B3A))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = Color(0xFFFFD56B),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = weather.tempCelsius,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = weather.condition,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .width(1.dp)
                        .height(30.dp)
                        .background(Color.White.copy(alpha = 0.18f))
                )

                Text(
                    text = weather.locationLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3 Compact Translucent Pills: UNMUTE | SLEEP | STOP
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactControlPill(
                    label = if (isMuted) "MUTE" else "UNMUTE",
                    borderColor = if (isMuted) StatusError.copy(alpha = 0.8f) else NeonViolet.copy(alpha = 0.7f),
                    onClick = onToggleMute,
                    tag = "home_unmute_pill"
                )
                CompactControlPill(
                    label = if (isSleeping) "WAKE" else "SLEEP",
                    borderColor = if (isSleeping) NeonCyan.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.38f),
                    onClick = onToggleSleep,
                    tag = "home_sleep_pill"
                )
                CompactControlPill(
                    label = "STOP",
                    borderColor = StatusError.copy(alpha = 0.78f),
                    onClick = onStopClick,
                    tag = "home_stop_pill"
                )
            }

            Spacer(Modifier.height(6.dp))

            // Dark Curved Arch Bottom Dock: Camera | Hero Mic | Chat + Bengali state label
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp),
                contentAlignment = Alignment.Center
            ) {
                // Curved glowing neon arc behind the bottom controls
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val archPath = Path().apply {
                        moveTo(0f, h * 0.45f)
                        quadraticTo(w * 0.5f, -h * 0.05f, w, h * 0.45f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(
                        path = archPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xDD0B1126), Color(0xFF050712))
                        )
                    )
                    val linePath = Path().apply {
                        moveTo(0f, h * 0.45f)
                        quadraticTo(w * 0.5f, -h * 0.05f, w, h * 0.45f)
                    }
                    drawPath(
                        path = linePath,
                        brush = Brush.horizontalGradient(
                            listOf(
                                NeonViolet.copy(alpha = 0.15f),
                                NeonCyan.copy(alpha = 0.72f),
                                NeonViolet.copy(alpha = 0.15f)
                            )
                        ),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left circular Camera Vision button
                        IconButton(
                            onClick = { onNavigate(MayaScreen.CAMERA_VISION) },
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC0D1630))
                                .border(1.4.dp, NeonCyan.copy(alpha = 0.78f), CircleShape)
                                .testTag("home_vision_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = stringResource(R.string.cd_camera_vision),
                                tint = NeonCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Center Hero Glowing Cyan Microphone Button
                        val isListening = mayaState == MayaState.LISTENING
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .scale(if (reducedMotion) 1f else micPulse)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        if (isListening) listOf(Color(0xFF1D4ED8), Color(0xFF0A1438))
                                        else listOf(Color(0xFF152A54), Color(0xFF0A1026))
                                    )
                                )
                                .border(
                                    width = 2.6.dp,
                                    brush = Brush.linearGradient(
                                        if (isListening) listOf(NeonCyan, NeonViolet)
                                        else listOf(NeonCyan, ElectricBlue)
                                    ),
                                    shape = CircleShape
                                )
                                .clickable(onClick = onMicClick)
                                .testTag("home_mic_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.cd_microphone),
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // Right circular Chat button
                        IconButton(
                            onClick = { onNavigate(MayaScreen.CHAT) },
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC0D1630))
                                .border(1.4.dp, NeonCyan.copy(alpha = 0.78f), CircleShape)
                                .testTag("home_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = stringResource(R.string.cd_chat),
                                tint = NeonCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    val bnCaption = when {
                        isSleeping -> "ঘুমাচ্ছে"
                        else -> mayaState.bnLabel
                    }
                    Text(
                        text = bnCaption,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (mayaState == MayaState.LISTENING) NeonCyan else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderMiniWaveform(bars: List<Float>, active: Boolean) {
    val heights = listOf(0.32f, 0.58f, 0.92f, 0.65f, 0.85f, 0.48f, 0.28f)
    Canvas(modifier = Modifier.size(width = 34.dp, height = 28.dp)) {
        val barW = size.width / 11f
        val gap = (size.width - barW * 7) / 6f
        val cy = size.height / 2f
        heights.forEachIndexed { idx, base ->
            val live = if (active) bars.getOrElse(idx * 3) { base }.coerceIn(0.2f, 1f) else base
            val halfH = (live * size.height * 0.46f).coerceAtLeast(3f)
            val x = idx * (barW + gap)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(NeonCyan, ElectricBlue)),
                topLeft = Offset(x, cy - halfH),
                size = Size(barW, halfH * 2f),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
private fun CompactControlPill(
    label: String,
    borderColor: Color,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(Color(0x9911142D))
            .border(1.dp, borderColor, RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            ),
            color = Color.White
        )
    }
}

private fun toBengaliDigits(input: String): String {
    val map = mapOf(
        '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
        '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
    )
    return input.map { map[it] ?: it }.joinToString("")
}
