package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.MayaState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Premium futuristic glassmorphism card with subtle neon gradient rim border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    accentColor: Color = NeonCyan,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseMod = modifier
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    GlassSurface.copy(alpha = 0.72f),
                    Color(0xFF0A1026).copy(alpha = 0.80f)
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.42f),
                    NeonViolet.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.08f)
                )
            ),
            shape = shape
        )
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(contentPadding)

    Column(modifier = baseMod, content = content)
}

/**
 * Neon pill button with minimum 48.dp touch target and glowing gradient fill.
 */
@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isSecondary: Boolean = false
) {
    val shape = RoundedCornerShape(18.dp)
    val bgBrush = if (!enabled) {
        Brush.horizontalGradient(listOf(Color(0xFF1F2840), Color(0xFF1F2840)))
    } else if (isSecondary) {
        Brush.horizontalGradient(listOf(GlassSurface.copy(alpha = 0.9f), Color(0xFF1B2446).copy(alpha = 0.9f)))
    } else {
        Brush.horizontalGradient(listOf(ElectricBlue, NeonCyan))
    }

    val borderColor = when {
        !enabled -> Color.White.copy(alpha = 0.1f)
        isSecondary -> NeonCyan.copy(alpha = 0.48f)
        else -> Color.White.copy(alpha = 0.28f)
    }

    val contentColor = when {
        !enabled -> TextSecondary.copy(alpha = 0.5f)
        isSecondary -> NeonCyan
        else -> Color(0xFF040712)
    }

    Box(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact status indicator pill showing real online/offline state or active voice state.
 */
@Composable
fun StatusPill(
    label: String,
    color: Color = StatusOnline,
    modifier: Modifier = Modifier
) {
    val animatedColor by animateColorAsState(color, tween(250), label = "pill_color")
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(animatedColor.copy(alpha = 0.14f))
            .border(1.dp, animatedColor.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(animatedColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = animatedColor,
            maxLines = 1
        )
    }
}

/**
 * Animated real-time audio waveform equalizer driven directly by microphone or speaker amplitude bars.
 */
@Composable
fun AudioWaveformVisualizer(
    bars: List<Float>,
    mayaState: MayaState,
    modifier: Modifier = Modifier
) {
    val primaryColor = when (mayaState) {
        MayaState.LISTENING -> NeonCyan
        MayaState.THINKING -> NeonViolet
        MayaState.SPEAKING -> ElectricBlue
        MayaState.ERROR -> StatusError
        MayaState.INTERRUPTED -> StatusWarning
        MayaState.IDLE -> NeonCyan.copy(alpha = 0.45f)
    }
    val secondaryColor = when (mayaState) {
        MayaState.SPEAKING -> NeonCyan
        MayaState.LISTENING -> NeonViolet
        else -> NeonViolet.copy(alpha = 0.55f)
    }

    Canvas(modifier = modifier.fillMaxWidth().height(42.dp)) {
        val count = bars.size.coerceAtLeast(1)
        val gap = size.width * 0.016f
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3f)
        val centerY = size.height / 2f
        val maxHalf = size.height * 0.46f

        bars.forEachIndexed { idx, rawAmp ->
            val amp = rawAmp.coerceIn(0.06f, 1f)
            val centerFactor = 1f - kotlin.math.abs((idx - (count - 1) / 2f) / (count / 2f)) * 0.35f
            val halfHeight = (amp * centerFactor * maxHalf).coerceAtLeast(3f)
            val x = idx * (barWidth + gap)
            val frac = idx.toFloat() / count.toFloat()
            val barColor = androidx.compose.ui.graphics.lerp(primaryColor, secondaryColor, frac)

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, centerY - halfHeight),
                size = Size(barWidth, halfHeight * 2f),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Consistent top bar for all secondary Maya AI screens with guaranteed 48.dp touch target back button.
 */
@Composable
fun MayaScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_navigate_back),
                tint = TextPrimary
            )
        }
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = NeonCyan,
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}
