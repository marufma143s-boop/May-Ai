package com.example.ui.avatar

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AvatarRenderMode
import com.example.core.LipSyncFrame
import com.example.core.MayaEmotion
import com.example.core.MayaState
import com.example.ui.theme.AvatarCollar
import com.example.ui.theme.AvatarHairDark
import com.example.ui.theme.AvatarHairMid
import com.example.ui.theme.AvatarHairSilver
import com.example.ui.theme.AvatarHairTip
import com.example.ui.theme.AvatarIrisBottom
import com.example.ui.theme.AvatarIrisMid
import com.example.ui.theme.AvatarIrisTop
import com.example.ui.theme.AvatarLipBottom
import com.example.ui.theme.AvatarLipTop
import com.example.ui.theme.AvatarMouthInside
import com.example.ui.theme.AvatarSkinBase
import com.example.ui.theme.AvatarSkinBlush
import com.example.ui.theme.AvatarSkinShade
import com.example.ui.theme.AvatarTongue
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Centerpiece animated human-like anime AI companion ("Maya").
 *
 * Supports two seamless render modes:
 * 1) LIVE_RIG: Real-time articulated 2.5D anime companion with natural breathing,
 *    irregular blinking, gaze tracking, hair physics sway, 8 emotional expressions,
 *    and EXACT viseme-based jaw/teeth/tongue/lip synchronization driven by actual audio.
 * 2) HOLO_PORTRAIT: High-resolution generated companion portrait with breathing parallax,
 *    holographic neon rings, and audio-reactive aura glow.
 */
@Composable
fun MayaAvatarView(
    mayaState: MayaState,
    emotion: MayaEmotion,
    lipSync: LipSyncFrame,
    audioEnergy: Float,
    renderMode: AvatarRenderMode,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "maya_avatar")
    val breath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (reducedMotion) 6000 else 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breath"
    )
    val haloAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (mayaState == MayaState.THINKING) 5200 else 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo"
    )

    // Natural irregular blinking loop
    var blinkTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            blinkTarget = 0f
            return@LaunchedEffect
        }
        while (true) {
            delay(Random.nextLong(2400L, 4800L))
            blinkTarget = 1f
            delay(110L)
            blinkTarget = 0f
            if (Random.nextFloat() < 0.22f) {
                delay(160L)
                blinkTarget = 1f
                delay(95L)
                blinkTarget = 0f
            }
        }
    }
    val blink by animateFloatAsState(
        targetValue = blinkTarget,
        animationSpec = tween(durationMillis = 75, easing = FastOutSlowInEasing),
        label = "blink"
    )

    // Gaze tracking targets driven by assistant state
    var gazeOffsetTarget by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(mayaState) {
        while (true) {
            gazeOffsetTarget = when (mayaState) {
                MayaState.LISTENING -> Offset(0f, 0f)
                MayaState.THINKING -> Offset(Random.nextFloat() * 0.5f + 0.15f, -0.45f)
                MayaState.SPEAKING -> Offset(Random.nextFloat() * 0.24f - 0.12f, Random.nextFloat() * 0.1f - 0.05f)
                MayaState.IDLE -> Offset(Random.nextFloat() * 0.36f - 0.18f, Random.nextFloat() * 0.18f - 0.09f)
                MayaState.INTERRUPTED -> Offset(0f, -0.1f)
                MayaState.ERROR -> Offset(0f, 0.25f)
            }
            delay(if (mayaState == MayaState.THINKING) 1400L else 2800L)
        }
    }
    val gazeX by animateFloatAsState(gazeOffsetTarget.x, spring(stiffness = 65f), label = "gazeX")
    val gazeY by animateFloatAsState(gazeOffsetTarget.y, spring(stiffness = 65f), label = "gazeY")

    // Smooth emotion brow/mouth articulation targets
    val browTiltTarget = when (emotion) {
        MayaEmotion.HAPPY, MayaEmotion.EXCITED -> -0.18f
        MayaEmotion.CURIOUS -> 0.28f
        MayaEmotion.SURPRISED -> 0f
        MayaEmotion.SAD -> -0.58f
        MayaEmotion.CONFUSED -> 0.52f
        MayaEmotion.APOLOGETIC -> -0.42f
        MayaEmotion.NEUTRAL -> -0.05f
    }
    val browRaiseTarget = when (emotion) {
        MayaEmotion.SURPRISED -> 0.9f
        MayaEmotion.EXCITED -> 0.45f
        MayaEmotion.CURIOUS -> 0.35f
        MayaEmotion.SAD -> -0.25f
        MayaEmotion.APOLOGETIC -> 0.1f
        else -> 0f
    }
    val smileTarget = when (emotion) {
        MayaEmotion.HAPPY -> 0.72f
        MayaEmotion.EXCITED -> 0.95f
        MayaEmotion.CURIOUS -> 0.22f
        MayaEmotion.SURPRISED -> -0.15f
        MayaEmotion.SAD -> -0.68f
        MayaEmotion.CONFUSED -> -0.25f
        MayaEmotion.APOLOGETIC -> -0.28f
        MayaEmotion.NEUTRAL -> 0.20f
    }
    val blushTarget = when (emotion) {
        MayaEmotion.HAPPY, MayaEmotion.EXCITED -> 0.65f
        MayaEmotion.APOLOGETIC -> 0.50f
        MayaEmotion.SURPRISED -> 0.35f
        else -> 0.18f
    }

    val browTilt by animateFloatAsState(browTiltTarget, tween(320), label = "browTilt")
    val browRaise by animateFloatAsState(browRaiseTarget, tween(320), label = "browRaise")
    val smile by animateFloatAsState(smileTarget, tween(320), label = "smile")
    val blush by animateFloatAsState(blushTarget, tween(400), label = "blush")

    val accentColor = when (mayaState) {
        MayaState.LISTENING -> NeonCyan
        MayaState.THINKING -> NeonViolet
        MayaState.SPEAKING -> ElectricBlue
        MayaState.INTERRUPTED -> StatusWarning
        MayaState.ERROR -> StatusError
        MayaState.IDLE -> NeonCyan
    }

    val avatarCd = stringResource(R.string.cd_avatar)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.92f)
            .semantics { contentDescription = "$avatarCd, state ${mayaState.label}, emotion ${emotion.label}" },
        contentAlignment = Alignment.Center
    ) {
        // Outer orbital holographic neon ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.48f
            val baseR = size.minDimension * 0.43f
            val energyPulse = audioEnergy.coerceIn(0f, 1f) * size.minDimension * 0.032f

            // Soft radial glow behind Maya
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.26f + audioEnergy * 0.18f),
                        NeonViolet.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = baseR * 1.28f + energyPulse
                ),
                radius = baseR * 1.28f + energyPulse,
                center = Offset(cx, cy)
            )

            // Rotating segmented neon ring
            rotate(degrees = if (reducedMotion) 0f else haloAngle, pivot = Offset(cx, cy)) {
                drawArc(
                    color = accentColor.copy(alpha = 0.65f),
                    startAngle = 0f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(cx - baseR - energyPulse, cy - baseR - energyPulse),
                    size = Size((baseR + energyPulse) * 2f, (baseR + energyPulse) * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = NeonViolet.copy(alpha = 0.55f),
                    startAngle = 140f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - baseR - energyPulse, cy - baseR - energyPulse),
                    size = Size((baseR + energyPulse) * 2f, (baseR + energyPulse) * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = CyberMagenta.copy(alpha = 0.4f),
                    startAngle = 275f,
                    sweepAngle = 45f,
                    useCenter = false,
                    topLeft = Offset(cx - baseR - energyPulse, cy - baseR - energyPulse),
                    size = Size((baseR + energyPulse) * 2f, (baseR + energyPulse) * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        if (renderMode == AvatarRenderMode.HOLO_PORTRAIT) {
            HoloPortraitView(
                accentColor = accentColor,
                breath = breath,
                audioEnergy = audioEnergy,
                reducedMotion = reducedMotion
            )
        } else {
            // Live articulated anime companion with exact viseme lip-sync
            Canvas(modifier = Modifier.fillMaxSize()) {
                val breathY = if (reducedMotion) 0f else sin(breath) * size.height * 0.011f
                val headTilt = when {
                    reducedMotion -> 0f
                    mayaState == MayaState.LISTENING -> 2.8f + sin(breath * 0.9f) * 1.2f
                    mayaState == MayaState.THINKING -> -4.2f + sin(breath * 0.8f) * 1.4f
                    mayaState == MayaState.SPEAKING -> sin(breath * 1.7f) * 2.2f
                    emotion == MayaEmotion.CURIOUS -> 5.0f
                    emotion == MayaEmotion.CONFUSED -> -5.5f
                    else -> sin(breath * 0.7f) * 1.3f
                }
                val hairSway = if (reducedMotion) 0f else sin(breath - 0.8f) * size.width * 0.016f
                drawMayaRiggedCharacter(
                    accentColor = accentColor,
                    breathY = breathY,
                    headTiltDeg = headTilt,
                    hairSway = hairSway,
                    blink = blink,
                    gazeX = gazeX,
                    gazeY = gazeY,
                    browTilt = browTilt,
                    browRaise = browRaise,
                    smile = smile,
                    blush = blush,
                    emotion = emotion,
                    mayaState = mayaState,
                    lipSync = lipSync,
                    audioEnergy = audioEnergy
                )
            }
        }
    }
}

@Composable
private fun HoloPortraitView(
    accentColor: Color,
    breath: Float,
    audioEnergy: Float,
    reducedMotion: Boolean
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_maya_portrait)
    } else null
    val bob = if (reducedMotion) 0f else sin(breath) * 6f

    Box(
        modifier = Modifier
            .fillMaxWidth(0.76f)
            .aspectRatio(0.84f)
            .padding(top = (bob.coerceAtLeast(0f)).dp)
            .clip(CircleShape)
            .border(
                width = (2f + audioEnergy * 2.5f).dp,
                brush = Brush.linearGradient(
                    listOf(accentColor, NeonViolet, ElectricBlue)
                ),
                shape = CircleShape
            )
            .background(Color(0xFF070A18)),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_maya_portrait,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle holographic sheen & audio reactive rim glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scanY = ((sin(breath * 0.5f) * 0.5f + 0.5f) * size.height)
            drawLine(
                color = accentColor.copy(alpha = 0.22f + audioEnergy * 0.25f),
                start = Offset(0f, scanY),
                end = Offset(size.width, scanY),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}

private fun DrawScope.drawMayaRiggedCharacter(
    accentColor: Color,
    breathY: Float,
    headTiltDeg: Float,
    hairSway: Float,
    blink: Float,
    gazeX: Float,
    gazeY: Float,
    browTilt: Float,
    browRaise: Float,
    smile: Float,
    blush: Float,
    emotion: MayaEmotion,
    mayaState: MayaState,
    lipSync: LipSyncFrame,
    audioEnergy: Float
) {
    val cx = size.width * 0.5f
    val headCy = size.height * 0.45f + breathY
    val u = size.minDimension * 0.22f // Unit scale proportional to head half-width

    // Clip gracefully inside lower circular holographic frame
    val frameClip = Path().apply {
        addOval(
            Rect(
                left = cx - size.minDimension * 0.415f,
                top = size.height * 0.055f,
                right = cx + size.minDimension * 0.415f,
                bottom = size.height * 0.905f
            )
        )
    }

    clipPath(frameClip) {
        // 1. Back flowing hair with subtle physics sway
        val backHair = Path().apply {
            moveTo(cx - u * 1.48f, headCy - u * 0.25f)
            cubicTo(
                cx - u * 1.75f + hairSway * 0.5f, headCy + u * 1.2f,
                cx - u * 1.95f + hairSway, headCy + u * 2.25f,
                cx - u * 1.25f + hairSway * 1.2f, headCy + u * 2.7f
            )
            lineTo(cx + u * 1.25f + hairSway * 1.2f, headCy + u * 2.7f)
            cubicTo(
                cx + u * 1.95f + hairSway, headCy + u * 2.25f,
                cx + u * 1.75f + hairSway * 0.5f, headCy + u * 1.2f,
                cx + u * 1.48f, headCy - u * 0.25f
            )
            close()
        }
        drawPath(
            path = backHair,
            brush = Brush.verticalGradient(
                colors = listOf(AvatarHairDark, AvatarHairMid, AvatarHairTip.copy(alpha = 0.85f)),
                startY = headCy - u * 1.4f,
                endY = headCy + u * 2.5f
            )
        )

        // 2. Shoulders & Torso (subtle breathing scale)
        translate(top = breathY * 0.65f) {
            val shoulders = Path().apply {
                moveTo(cx - u * 1.55f, headCy + u * 2.45f)
                quadraticTo(cx - u * 1.32f, headCy + u * 1.52f, cx - u * 0.48f, headCy + u * 1.42f)
                lineTo(cx + u * 0.48f, headCy + u * 1.42f)
                quadraticTo(cx + u * 1.32f, headCy + u * 1.52f, cx + u * 1.55f, headCy + u * 2.45f)
                close()
            }
            drawPath(
                path = shoulders,
                brush = Brush.verticalGradient(
                    colors = listOf(AvatarCollar, Color(0xFF0A1024)),
                    startY = headCy + u * 1.4f,
                    endY = headCy + u * 2.5f
                )
            )
            // Neon cyan trim on shoulders
            drawPath(
                path = shoulders,
                color = accentColor.copy(alpha = 0.48f),
                style = Stroke(width = 2.2f, join = StrokeJoin.Round)
            )

            // Neck
            val neck = Path().apply {
                moveTo(cx - u * 0.30f, headCy + u * 0.82f)
                lineTo(cx + u * 0.30f, headCy + u * 0.82f)
                lineTo(cx + u * 0.38f, headCy + u * 1.58f)
                lineTo(cx - u * 0.38f, headCy + u * 1.58f)
                close()
            }
            drawPath(
                path = neck,
                brush = Brush.verticalGradient(
                    colors = listOf(AvatarSkinShade, AvatarSkinBase),
                    startY = headCy + u * 0.88f,
                    endY = headCy + u * 1.45f
                )
            )

            // Futuristic cyber collar & glowing chest AI core
            val collar = Path().apply {
                moveTo(cx - u * 0.42f, headCy + u * 1.24f)
                quadraticTo(cx, headCy + u * 1.46f, cx + u * 0.42f, headCy + u * 1.24f)
                lineTo(cx + u * 0.56f, headCy + u * 1.66f)
                quadraticTo(cx, headCy + u * 2.02f, cx - u * 0.56f, headCy + u * 1.66f)
                close()
            }
            drawPath(
                path = collar,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF172447), Color(0xFF0B1228))
                )
            )
            drawPath(
                path = collar,
                color = accentColor.copy(alpha = 0.72f),
                style = Stroke(width = 2.4f)
            )
            // Luminous diamond core pulsing with voice energy
            val coreY = headCy + u * 1.62f
            val coreS = u * (0.14f + audioEnergy * 0.04f)
            val diamond = Path().apply {
                moveTo(cx, coreY - coreS)
                lineTo(cx + coreS * 0.75f, coreY)
                lineTo(cx, coreY + coreS)
                lineTo(cx - coreS * 0.75f, coreY)
                close()
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.55f + audioEnergy * 0.35f), Color.Transparent),
                    center = Offset(cx, coreY),
                    radius = coreS * 3.0f
                ),
                radius = coreS * 3.0f,
                center = Offset(cx, coreY)
            )
            drawPath(path = diamond, color = accentColor)
        }

        // 3. Head, earpieces, face, eyes, brows, viseme mouth & bangs (rotate together)
        rotate(degrees = headTiltDeg, pivot = Offset(cx, headCy + u * 0.85f)) {
            // Luminous translucent cyber earpieces
            drawCyberEarpiece(cx - u * 1.02f, headCy + u * 0.06f, u, left = true, accentColor, audioEnergy)
            drawCyberEarpiece(cx + u * 1.02f, headCy + u * 0.06f, u, left = false, accentColor, audioEnergy)

            // Face contour with subtle jaw drop driven directly by lip-sync openness!
            val jawDrop = lipSync.openness * u * 0.14f
            val facePath = Path().apply {
                moveTo(cx - u * 0.96f, headCy - u * 0.25f)
                cubicTo(cx - u * 0.96f, headCy - u * 1.25f, cx + u * 0.96f, headCy - u * 1.25f, cx + u * 0.96f, headCy - u * 0.25f)
                cubicTo(
                    cx + u * 0.96f, headCy + u * 0.48f,
                    cx + u * 0.46f, headCy + u * 0.96f + jawDrop,
                    cx, headCy + u * 1.06f + jawDrop
                )
                cubicTo(
                    cx - u * 0.46f, headCy + u * 0.96f + jawDrop,
                    cx - u * 0.96f, headCy + u * 0.48f,
                    cx - u * 0.96f, headCy - u * 0.25f
                )
                close()
            }
            drawPath(
                path = facePath,
                brush = Brush.verticalGradient(
                    colors = listOf(AvatarSkinBase, AvatarSkinBase, AvatarSkinShade),
                    startY = headCy - u * 0.8f,
                    endY = headCy + u * 1.1f + jawDrop
                )
            )
            // Soft neon rim highlight along cheek edges
            drawPath(
                path = facePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        NeonViolet.copy(alpha = 0.28f),
                        Color.Transparent,
                        NeonCyan.copy(alpha = 0.30f)
                    )
                ),
                style = Stroke(width = 3.2f)
            )

            // Soft cheek blush
            val blushY = headCy + u * 0.30f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(AvatarSkinBlush.copy(alpha = blush * 0.42f), Color.Transparent),
                    center = Offset(cx - u * 0.56f, blushY),
                    radius = u * 0.28f
                ),
                topLeft = Offset(cx - u * 0.80f, blushY - u * 0.14f),
                size = Size(u * 0.48f, u * 0.28f)
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(AvatarSkinBlush.copy(alpha = blush * 0.42f), Color.Transparent),
                    center = Offset(cx + u * 0.56f, blushY),
                    radius = u * 0.28f
                ),
                topLeft = Offset(cx + u * 0.32f, blushY - u * 0.14f),
                size = Size(u * 0.48f, u * 0.28f)
            )

            // Expressive Anime Eyes (left & right)
            val eyeY = headCy - u * 0.01f
            val eyeSpread = u * 0.44f
            drawAnimeEye(cx - eyeSpread, eyeY, u, left = true, blink, gazeX, gazeY, emotion)
            drawAnimeEye(cx + eyeSpread, eyeY, u, left = false, blink, gazeX, gazeY, emotion)

            // Articulated Eyebrows
            val browY = eyeY - u * (0.34f + browRaise * 0.10f)
            drawEyebrow(cx - eyeSpread, browY, u, left = true, tilt = browTilt, emotion = emotion)
            drawEyebrow(cx + eyeSpread, browY, u, left = false, tilt = browTilt, emotion = emotion)

            // Delicate nose bridge highlight
            val noseY = headCy + u * 0.33f
            drawLine(
                color = AvatarSkinShade.copy(alpha = 0.85f),
                start = Offset(cx + u * 0.02f, noseY - u * 0.06f),
                end = Offset(cx - u * 0.03f, noseY + u * 0.03f),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )

            // === REAL-TIME VISEME LIP-SYNC MOUTH ===
            val mouthY = headCy + u * 0.61f + jawDrop * 0.35f
            drawVisemeMouth(
                cx = cx,
                cy = mouthY,
                u = u,
                lipSync = lipSync,
                smile = smile
            )

            // Upper crown hair & layered bangs
            drawFrontHair(cx, headCy, u, hairSway, accentColor)

            // Thinking floating question/spark orbs above head
            if (mayaState == MayaState.THINKING || emotion == MayaEmotion.CURIOUS) {
                val orbColor = if (mayaState == MayaState.THINKING) NeonViolet else NeonCyan
                for (i in 0..2) {
                    val phase = (i * 1.1f) + hairSway * 0.03f
                    val ox = cx + u * (1.05f + i * 0.22f)
                    val oy = headCy - u * (0.95f + i * 0.24f) + sin(phase * 2f) * 6f
                    drawCircle(orbColor.copy(alpha = 0.65f - i * 0.12f), radius = u * (0.055f + i * 0.015f), center = Offset(ox, oy))
                }
            }
            // Excited / Happy neon sparkles
            if (emotion == MayaEmotion.EXCITED || emotion == MayaEmotion.HAPPY) {
                drawSparkle(cx - u * 1.18f, headCy - u * 0.65f, u * 0.12f, NeonCyan.copy(alpha = 0.8f))
                drawSparkle(cx + u * 1.22f, headCy - u * 0.82f, u * 0.14f, CyberMagenta.copy(alpha = 0.75f))
            }
        }
    }
}

private fun DrawScope.drawAnimeEye(
    cx: Float,
    cy: Float,
    u: Float,
    left: Boolean,
    blink: Float,
    gazeX: Float,
    gazeY: Float,
    emotion: MayaEmotion
) {
    val eyeW = u * 0.44f
    val baseH = if (emotion == MayaEmotion.SURPRISED) u * 0.34f else u * 0.28f
    val openFactor = (1f - blink).coerceIn(0.05f, 1f)
    val eyeH = baseH * openFactor

    if (openFactor <= 0.14f || (emotion == MayaEmotion.HAPPY && blink > 0.4f)) {
        // Closed curved eyelash line
        val closed = Path().apply {
            moveTo(cx - eyeW * 0.55f, cy + u * 0.02f)
            quadraticTo(cx, cy + u * (if (emotion == MayaEmotion.HAPPY) -0.10f else 0.08f), cx + eyeW * 0.55f, cy + u * 0.02f)
        }
        drawPath(closed, Color(0xFF1A1432), style = Stroke(width = u * 0.055f, cap = StrokeCap.Round))
        return
    }

    // Eye sclera oval
    val scleraPath = Path().apply {
        addOval(Rect(cx - eyeW / 2f, cy - eyeH / 2f, cx + eyeW / 2f, cy + eyeH / 2f))
    }
    drawPath(scleraPath, Color(0xFFFDFDFF))

    clipPath(scleraPath) {
        // Subtle top sclera shadow
        drawRect(
            color = Color(0xFFD6DCF5).copy(alpha = 0.65f),
            topLeft = Offset(cx - eyeW / 2f, cy - eyeH / 2f),
            size = Size(eyeW, eyeH * 0.34f)
        )

        // Iris + Pupil tracking gaze smoothly
        val irisX = cx + gazeX * u * 0.10f
        val irisY = cy + gazeY * u * 0.07f + u * 0.01f
        val irisR = u * (if (emotion == MayaEmotion.SURPRISED) 0.14f else 0.16f)

        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(AvatarIrisTop, AvatarIrisMid, AvatarIrisBottom),
                startY = irisY - irisR,
                endY = irisY + irisR
            ),
            radius = irisR,
            center = Offset(irisX, irisY)
        )
        // Pupil
        drawCircle(
            color = Color(0xFF0E0924),
            radius = irisR * 0.45f,
            center = Offset(irisX, irisY)
        )
        // Glowing lower iris crescent
        drawArc(
            color = NeonCyan.copy(alpha = 0.85f),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(irisX - irisR * 0.72f, irisY - irisR * 0.72f),
            size = Size(irisR * 1.44f, irisR * 1.44f),
            style = Stroke(width = u * 0.03f, cap = StrokeCap.Round)
        )
        // Twin specular catchlights
        drawCircle(Color.White, radius = irisR * 0.25f, center = Offset(irisX - irisR * 0.34f, irisY - irisR * 0.32f))
        drawCircle(Color.White.copy(alpha = 0.85f), radius = irisR * 0.12f, center = Offset(irisX + irisR * 0.32f, irisY + irisR * 0.28f))
    }

    // Crisp dark anime upper eyelash arch
    val dir = if (left) -1f else 1f
    val lash = Path().apply {
        moveTo(cx - eyeW * 0.56f, cy - eyeH * 0.15f + (if (left) -u * 0.02f else u * 0.01f))
        quadraticTo(cx, cy - eyeH * 0.68f, cx + eyeW * 0.56f, cy - eyeH * 0.15f + (if (left) u * 0.01f else -u * 0.02f))
    }
    drawPath(lash, Color(0xFF191330), style = Stroke(width = u * 0.068f, cap = StrokeCap.Round))
    // Outer wing accent
    drawLine(
        color = Color(0xFF191330),
        start = Offset(cx + dir * eyeW * 0.48f, cy - eyeH * 0.18f),
        end = Offset(cx + dir * eyeW * 0.62f, cy - eyeH * 0.36f),
        strokeWidth = u * 0.036f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawEyebrow(
    cx: Float,
    cy: Float,
    u: Float,
    left: Boolean,
    tilt: Float,
    emotion: MayaEmotion
) {
    val dir = if (left) 1f else -1f
    val asym = if (emotion == MayaEmotion.CURIOUS || emotion == MayaEmotion.CONFUSED) {
        if (left) -u * 0.05f else u * 0.04f
    } else 0f

    val innerY = cy + asym - tilt * u * 0.08f
    val outerY = cy + asym + tilt * u * 0.08f
    val halfW = u * 0.25f

    val path = Path().apply {
        moveTo(cx - dir * halfW, outerY)
        quadraticTo(cx, minOf(innerY, outerY) - u * 0.05f, cx + dir * halfW, innerY)
    }
    drawPath(path, AvatarHairDark.copy(alpha = 0.88f), style = Stroke(width = u * 0.042f, cap = StrokeCap.Round))
}

/**
 * Exact phoneme/viseme-driven mouth rendering:
 * Adjusts horizontal width, roundness, vertical jaw opening, teeth, tongue, and resting smile.
 */
private fun DrawScope.drawVisemeMouth(
    cx: Float,
    cy: Float,
    u: Float,
    lipSync: LipSyncFrame,
    smile: Float
) {
    val open = lipSync.openness.coerceIn(0f, 1f)
    val widthFactor = 0.55f + lipSync.width * 0.65f
    val halfW = u * 0.26f * widthFactor * (1f - lipSync.roundness * 0.36f)
    val openH = open * u * 0.28f

    if (open < 0.06f) {
        // Resting / MBP pressed lips shaped smoothly by emotion smile
        val cornerLift = -smile * u * 0.07f
        val path = Path().apply {
            moveTo(cx - halfW, cy + cornerLift)
            quadraticTo(cx, cy + smile * u * 0.055f, cx + halfW, cy + cornerLift)
        }
        drawPath(path, Color(0xFF9E445A), style = Stroke(width = u * 0.036f, cap = StrokeCap.Round))
        // Soft glossy lower lip highlight
        drawOval(
            color = AvatarLipBottom.copy(alpha = 0.55f),
            topLeft = Offset(cx - halfW * 0.45f, cy + u * 0.045f),
            size = Size(halfW * 0.9f, u * 0.055f)
        )
        return
    }

    // Open mouth shape (rounded for O/U, spread for E/I, tall for A)
    val cornerDrop = (1f - lipSync.roundness) * (-smile * u * 0.035f)
    val mouthPath = Path().apply {
        moveTo(cx - halfW, cy + cornerDrop)
        cubicTo(
            cx - halfW * 0.55f, cy - openH * 0.42f,
            cx + halfW * 0.55f, cy - openH * 0.42f,
            cx + halfW, cy + cornerDrop
        )
        cubicTo(
            cx + halfW * 0.58f, cy + openH * 1.15f,
            cx - halfW * 0.58f, cy + openH * 1.15f,
            cx - halfW, cy + cornerDrop
        )
        close()
    }

    drawPath(mouthPath, AvatarMouthInside)

    clipPath(mouthPath) {
        // Upper teeth visible during speech except tight O/U
        if (open > 0.14f && lipSync.roundness < 0.72f) {
            drawRoundRect(
                color = Color(0xFFFFFAFC),
                topLeft = Offset(cx - halfW * 0.78f, cy - openH * 0.36f),
                size = Size(halfW * 1.56f, openH * 0.38f),
                cornerRadius = CornerRadius(u * 0.03f, u * 0.03f)
            )
        }
        // Soft pink tongue curving at bottom of open mouth
        if (open > 0.22f) {
            drawOval(
                color = AvatarTongue,
                topLeft = Offset(cx - halfW * 0.65f, cy + openH * 0.35f),
                size = Size(halfW * 1.3f, openH * 0.85f)
            )
        }
    }

    // Soft sculpted lips outline
    drawPath(
        mouthPath,
        brush = Brush.verticalGradient(listOf(AvatarLipTop, AvatarLipBottom)),
        style = Stroke(width = u * 0.042f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawFrontHair(
    cx: Float,
    headCy: Float,
    u: Float,
    hairSway: Float,
    accentColor: Color
) {
    // Main crown volume
    val crown = Path().apply {
        moveTo(cx - u * 1.24f, headCy + u * 0.05f)
        cubicTo(cx - u * 1.36f, headCy - u * 1.28f, cx - u * 0.58f, headCy - u * 1.52f, cx, headCy - u * 1.48f)
        cubicTo(cx + u * 0.58f, headCy - u * 1.52f, cx + u * 1.36f, headCy - u * 1.28f, cx + u * 1.24f, headCy + u * 0.05f)
        quadraticTo(cx + u * 0.92f, headCy - u * 0.62f, cx + u * 0.48f, headCy - u * 0.36f)
        // Center swept anime bangs
        quadraticTo(cx + u * 0.28f, headCy - u * 0.80f, cx + u * 0.06f, headCy - u * 0.22f)
        quadraticTo(cx - u * 0.08f, headCy - u * 0.72f, cx - u * 0.32f, headCy - u * 0.26f)
        quadraticTo(cx - u * 0.58f, headCy - u * 0.76f, cx - u * 0.84f, headCy - u * 0.16f)
        close()
    }
    drawPath(
        path = crown,
        brush = Brush.verticalGradient(
            colors = listOf(AvatarHairDark, AvatarHairMid, AvatarHairSilver.copy(alpha = 0.78f)),
            startY = headCy - u * 1.5f,
            endY = headCy - u * 0.1f
        )
    )

    // Silky anime specular hair halo sheen
    val sheen = Path().apply {
        moveTo(cx - u * 0.78f, headCy - u * 0.88f)
        quadraticTo(cx, headCy - u * 1.15f, cx + u * 0.78f, headCy - u * 0.88f)
    }
    drawPath(
        sheen,
        color = Color.White.copy(alpha = 0.36f),
        style = Stroke(width = u * 0.075f, cap = StrokeCap.Round)
    )

    // Left & right cheek-framing locks with cyan glowing tips & sway
    val leftLock = Path().apply {
        moveTo(cx - u * 0.95f, headCy - u * 0.35f)
        quadraticTo(cx - u * 1.24f + hairSway * 0.4f, headCy + u * 0.6f, cx - u * 0.86f + hairSway * 0.8f, headCy + u * 1.62f)
        quadraticTo(cx - u * 0.72f + hairSway * 0.6f, headCy + u * 0.8f, cx - u * 0.76f, headCy - u * 0.12f)
        close()
    }
    val rightLock = Path().apply {
        moveTo(cx + u * 0.95f, headCy - u * 0.35f)
        quadraticTo(cx + u * 1.24f + hairSway * 0.4f, headCy + u * 0.6f, cx + u * 0.86f + hairSway * 0.8f, headCy + u * 1.62f)
        quadraticTo(cx + u * 0.72f + hairSway * 0.6f, headCy + u * 0.8f, cx + u * 0.76f, headCy - u * 0.12f)
        close()
    }
    val lockBrush = Brush.verticalGradient(
        colors = listOf(AvatarHairMid, AvatarHairSilver.copy(alpha = 0.8f), accentColor.copy(alpha = 0.9f)),
        startY = headCy - u * 0.3f,
        endY = headCy + u * 1.65f
    )
    drawPath(leftLock, lockBrush)
    drawPath(rightLock, lockBrush)
}

private fun DrawScope.drawCyberEarpiece(
    x: Float,
    y: Float,
    u: Float,
    left: Boolean,
    accentColor: Color,
    audioEnergy: Float
) {
    val dir = if (left) -1f else 1f
    val fin = Path().apply {
        moveTo(x, y + u * 0.25f)
        quadraticTo(x + dir * u * 0.42f, y + u * 0.05f, x + dir * u * 0.48f, y - u * 0.52f)
        quadraticTo(x + dir * u * 0.20f, y - u * 0.12f, x, y + u * 0.05f)
        close()
    }
    drawPath(
        fin,
        brush = Brush.verticalGradient(
            listOf(accentColor.copy(alpha = 0.82f + audioEnergy * 0.18f), ElectricBlue.copy(alpha = 0.35f))
        )
    )
    drawPath(fin, accentColor.copy(alpha = 0.95f), style = Stroke(width = 1.8f))
}

private fun DrawScope.drawSparkle(cx: Float, cy: Float, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(cx, cy - r)
        quadraticTo(cx, cy, cx + r, cy)
        quadraticTo(cx, cy, cx, cy + r)
        quadraticTo(cx, cy, cx - r, cy)
        quadraticTo(cx, cy, cx, cy - r)
        close()
    }
    drawPath(p, color)
}
