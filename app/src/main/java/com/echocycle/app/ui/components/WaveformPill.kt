package com.echocycle.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun WaveformPill(
    bars: List<Float>,
    isActive: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val idleColor = Color.White.copy(alpha = if (isActive) 0.48f else 0.22f)

    val phase = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "waveform_play")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_progress"
        )
        p
    } else 0f

    val safeBars = if (bars.isEmpty()) {
        List(16) { i -> 0.28f + 0.62f * abs(sin(i * 0.7)).toFloat() }
    } else {
        bars.take(20)
    }

    Canvas(
        modifier = modifier
            .width(64.dp)
            .height(22.dp)
    ) {
        val count = safeBars.size
        if (count == 0) return@Canvas
        val slot = size.width / count
        val barWidth = (slot * 0.56f).coerceAtLeast(1.5.dp.toPx())
        val playHead = if (isPlaying) phase * count else -1f

        for (i in 0 until count) {
            val baseAmp = safeBars[i].coerceIn(0.16f, 1.0f)
            val animAmp = if (isPlaying) {
                (baseAmp * (0.72f + 0.38f * abs(sin((phase * 6.28f) + i * 0.65f)).toFloat()))
                    .coerceIn(0.18f, 1.0f)
            } else {
                baseAmp
            }
            val barH = size.height * animAmp
            val x = i * slot + (slot - barWidth) / 2f
            val y = (size.height - barH) / 2f
            val barColor = when {
                isPlaying && i <= playHead -> activeColor
                isActive && i % 3 == 0 -> activeColor.copy(alpha = 0.85f)
                else -> idleColor
            }
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
