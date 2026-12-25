package com.echocycle.app.ui.components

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.echocycle.app.ui.theme.LocalEchoSkin
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AmbientBackdrop(
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val skin = LocalEchoSkin.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val transition = rememberInfiniteTransition(label = "ambient_aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(skin.canvasColor)
            .hazeSource(hazeState)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val glowAlpha = skin.ambientGlowAlpha

            // Primary Gemini-style aurora orb drifting behind the hero
            val c1 = Offset(
                x = w * (0.50f + 0.16f * cos(phase)),
                y = h * (0.20f + 0.06f * sin(phase * 1.2f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = glowAlpha),
                        primary.copy(alpha = glowAlpha * 0.25f),
                        Color.Transparent
                    ),
                    center = c1,
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = c1
            )

            // Secondary lower-right harmonic orb
            val c2 = Offset(
                x = w * (0.85f - 0.18f * sin(phase * 0.8f)),
                y = h * (0.76f + 0.08f * cos(phase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tertiary.copy(alpha = glowAlpha * 0.65f),
                        Color.Transparent
                    ),
                    center = c2,
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = c2
            )

            // Tertiary left edge whisper
            val c3 = Offset(
                x = w * (0.12f + 0.10f * sin(phase)),
                y = h * (0.52f - 0.08f * cos(phase * 1.3f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondary.copy(alpha = glowAlpha * 0.50f),
                        Color.Transparent
                    ),
                    center = c3,
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = c3
            )

            // Subtle geometric HUD grid strictly for Liquid Glass HUD skin
            if (skin.showHudGrid) {
                val step = 38.dp.toPx()
                val lineColor = Color.White.copy(alpha = 0.032f)
                var x = 0f
                while (x < w) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < h) {
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    y += step
                }
            }
        }
    }
}
