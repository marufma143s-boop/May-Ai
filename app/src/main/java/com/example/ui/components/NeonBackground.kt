package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.core.MayaState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StatusError
import com.example.ui.theme.VoidBlack
import kotlin.math.cos
import kotlin.math.sin

private data class AmbientParticle(
    val baseX: Float,
    val baseY: Float,
    val radius: Float,
    val speed: Float,
    val phase: Float,
    val isCyan: Boolean
)

/**
 * Hardware-friendly animated futuristic background combining generated cosmic backdrop,
 * reactive state-driven volumetric lighting, and subtle floating particles.
 * Respects reducedMotion & batterySaver preferences.
 */
@Composable
fun NeonBackground(
    mayaState: MayaState = MayaState.IDLE,
    reducedMotion: Boolean = false,
    batterySaver: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_maya_bg)
    } else null

    val particles = remember {
        List(26) { i ->
            val seed = (i + 1) * 73.137f
            AmbientParticle(
                baseX = ((seed * 1.618f) % 1f).let { if (it < 0) it + 1f else it },
                baseY = ((seed * 2.718f) % 1f).let { if (it < 0) it + 1f else it },
                radius = 1.4f + (i % 4) * 0.85f,
                speed = 0.4f + (i % 5) * 0.18f,
                phase = i * 0.72f,
                isCyan = i % 2 == 0
            )
        }
    }

    val animate = !reducedMotion && !batterySaver
    val infinite = rememberInfiniteTransition(label = "neon_bg")
    val t by if (animate) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "bg_phase"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    val stateAccent = when (mayaState) {
        MayaState.LISTENING -> NeonCyan
        MayaState.THINKING -> NeonViolet
        MayaState.SPEAKING -> ElectricBlue
        MayaState.ERROR -> StatusError
        MayaState.INTERRUPTED -> Color(0xFFFFB74D)
        MayaState.IDLE -> NeonCyan
    }

    Box(modifier = modifier.fillMaxSize().background(VoidBlack)) {
        AsyncImage(
            model = R.drawable.img_maya_bg,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alpha = if (batterySaver) 0.42f else 0.72f,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle dynamic volumetric bloom & drifting particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val driftX = sin(t) * w * 0.06f
            val driftY = cos(t) * h * 0.04f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonViolet.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(w * 0.18f + driftX, h * 0.18f + driftY),
                    radius = w * 0.75f
                ),
                radius = w * 0.75f,
                center = Offset(w * 0.18f + driftX, h * 0.18f + driftY)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(stateAccent.copy(alpha = 0.17f), Color.Transparent),
                    center = Offset(w * 0.82f - driftX, h * 0.32f - driftY),
                    radius = w * 0.70f
                ),
                radius = w * 0.70f,
                center = Offset(w * 0.82f - driftX, h * 0.32f - driftY)
            )

            if (!batterySaver) {
                particles.forEach { p ->
                    val px = p.baseX * w + sin(t * p.speed + p.phase) * 20f
                    val py = ((p.baseY * h - (t * p.speed * 14f)) % h + h) % h
                    val alpha = (0.18f + 0.35f * (0.5f + 0.5f * sin(t * 1.5f + p.phase)))
                    val color = if (p.isCyan) NeonCyan else NeonViolet
                    drawCircle(
                        color = color.copy(alpha = alpha),
                        radius = p.radius * density,
                        center = Offset(px, py)
                    )
                }
            }
        }

        content()
    }
}
