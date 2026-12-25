package com.echocycle.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.echocycle.app.model.AppSkin
import com.echocycle.app.model.PackEmblem
import com.echocycle.app.ui.theme.LocalEchoSkin
import kotlinx.coroutines.launch

@Composable
fun LivingSoundOrb(
    emblem: PackEmblem,
    isActive: Boolean,
    isMuted: Boolean,
    pulseToken: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp
) {
    val skin = LocalEchoSkin.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val infinite = rememberInfiniteTransition(label = "orb_life")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive && !isMuted) 9_500 else 22_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )
    val morphProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "polygon_morph"
    )
    val eqPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )

    // Pulse ripple + elastic pop triggered every time a rotation happens
    val rippleProgress = remember { Animatable(1f) }
    val scaleBurst = remember { Animatable(1f) }
    LaunchedEffect(pulseToken) {
        if (pulseToken > 0) {
            launch {
                rippleProgress.snapTo(0f)
                rippleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
                )
            }
            launch {
                scaleBurst.snapTo(0.88f)
                scaleBurst.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = skin.orbScaleDamping,
                        stiffness = skin.orbScaleStiffness
                    )
                )
            }
        }
    }

    // Build AndroidX graphics-shapes Morph once per skin!
    val shapeMorph = remember(skin.skin) {
        when (skin.skin) {
            AppSkin.GEMINI_SILK -> Morph(
                start = RoundedPolygon.star(
                    numVerticesPerRadius = 8,
                    innerRadius = 0.84f,
                    rounding = CornerRounding(0.45f)
                ),
                end = RoundedPolygon.circle(numVertices = 12)
            )
            AppSkin.M3_ARCADE -> Morph(
                start = RoundedPolygon.star(
                    numVerticesPerRadius = 10,
                    innerRadius = 0.78f,
                    rounding = CornerRounding(0.32f)
                ),
                end = RoundedPolygon.star(
                    numVerticesPerRadius = 4,
                    innerRadius = 0.80f,
                    rounding = CornerRounding(0.45f)
                )
            )
            AppSkin.LIQUID_GLASS_HUD -> Morph(
                start = RoundedPolygon(
                    numVertices = 6,
                    rounding = CornerRounding(0.28f)
                ),
                end = RoundedPolygon.circle(numVertices = 12)
            )
        }
    }

    val androidMatrix = remember { android.graphics.Matrix() }
    val androidPath = remember { android.graphics.Path() }

    Box(
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val coreScale = scaleBurst.value

            // Expanding pulse ripples
            val rp = rippleProgress.value
            if (rp < 0.99f) {
                val r1 = minDim * (0.34f + rp * 0.18f)
                drawCircle(
                    color = primary.copy(alpha = (1f - rp) * 0.65f),
                    radius = r1,
                    center = center,
                    style = Stroke(width = (3.dp.toPx() * (1f - rp * 0.6f)).coerceAtLeast(1f))
                )
                val rp2 = ((rp - 0.16f).coerceAtLeast(0f) / 0.84f)
                if (rp2 > 0f && rp2 < 1f) {
                    val r2 = minDim * (0.34f + rp2 * 0.16f)
                    drawCircle(
                        color = tertiary.copy(alpha = (1f - rp2) * 0.45f),
                        radius = r2,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            // Soft outer aura halo
            val haloAlpha = when {
                isMuted -> 0.12f
                isActive -> 0.34f
                else -> 0.18f
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = haloAlpha), Color.Transparent),
                    center = center,
                    radius = minDim * 0.50f
                ),
                radius = minDim * 0.50f,
                center = center
            )

            // Rotating Gemini conic halo ring
            rotate(degrees = ringRotation, pivot = center) {
                val ringRadius = minDim * 0.38f
                val strokeColors = if (isMuted) {
                    listOf(Color.White.copy(0.22f), Color.White.copy(0.06f), Color.White.copy(0.22f))
                } else {
                    listOf(primary, secondary, tertiary, primary)
                }
                drawCircle(
                    brush = Brush.sweepGradient(colors = strokeColors, center = center),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(
                        width = if (skin.skin == AppSkin.M3_ARCADE) 5.dp.toPx() else 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                )
            }

            // Morphing central polygon body
            shapeMorph.toPath(progress = morphProgress, path = androidPath)
            androidMatrix.reset()
            val bodyRadius = minDim * 0.31f * coreScale
            androidMatrix.setScale(bodyRadius, bodyRadius)
            androidMatrix.postTranslate(center.x, center.y)
            androidPath.transform(androidMatrix)
            val composePath: Path = androidPath.asComposePath()

            val bodyBrush = when {
                isMuted -> Brush.radialGradient(
                    colors = listOf(Color(0xFF33394A), Color(0xFF1A1E2B)),
                    center = Offset(center.x - bodyRadius * 0.25f, center.y - bodyRadius * 0.25f),
                    radius = bodyRadius * 1.4f
                )
                skin.skin == AppSkin.LIQUID_GLASS_HUD -> Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        primary.copy(alpha = 0.32f),
                        tertiary.copy(alpha = 0.16f)
                    ),
                    start = Offset(center.x - bodyRadius, center.y - bodyRadius),
                    end = Offset(center.x + bodyRadius, center.y + bodyRadius)
                )
                else -> Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.95f), primary, Color(0xFF171426)),
                    center = Offset(center.x - bodyRadius * 0.28f, center.y - bodyRadius * 0.30f),
                    radius = bodyRadius * 1.45f
                )
            }

            drawPath(path = composePath, brush = bodyBrush)
            drawPath(
                path = composePath,
                color = Color.White.copy(alpha = if (isMuted) 0.16f else 0.30f),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        // Foreground emblem icon + mini live equalizer
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = scaleBurst.value
                scaleY = scaleBurst.value
            }
        ) {
            Icon(
                painter = painterResource(emblem.toLucideRes()),
                contentDescription = emblem.label,
                tint = Color.White.copy(alpha = if (isMuted) 0.55f else 0.98f),
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            MiniEqualizerBars(
                phase = eqPhase,
                active = isActive && !isMuted,
                barColor = Color.White.copy(alpha = if (isMuted) 0.35f else 0.92f)
            )
        }
    }
}

@Composable
private fun MiniEqualizerBars(
    phase: Float,
    active: Boolean,
    barColor: Color
) {
    Canvas(
        modifier = Modifier
            .width(28.dp)
            .height(12.dp)
    ) {
        val count = 4
        val barWidth = 3.dp.toPx()
        val gap = (size.width - barWidth * count) / (count - 1)
        for (i in 0 until count) {
            val factor = if (active) {
                (0.35f + 0.65f * ((kotlin.math.sin(phase + i * 1.15f) + 1f) / 2f))
            } else {
                0.25f + (i % 2) * 0.12f
            }
            val barH = size.height * factor
            val x = i * (barWidth + gap)
            val y = size.height - barH
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
