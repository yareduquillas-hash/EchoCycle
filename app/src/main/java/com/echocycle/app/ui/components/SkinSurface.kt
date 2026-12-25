package com.echocycle.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.echocycle.app.ui.theme.LocalEchoSkin
import com.echocycle.app.ui.theme.LocalHazeState
import com.kyant.capsule.ContinuousRoundedRectangle
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun SkinSurface(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    accentBorderColor: Color? = null,
    surfaceAlphaOverride: Float? = null,
    cornerRadiusOverride: Dp? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val skin = LocalEchoSkin.current
    val hazeState = LocalHazeState.current
    val resolvedShape = shape ?: ContinuousRoundedRectangle(cornerRadiusOverride ?: skin.cardCornerDp)
    val surfaceAlpha = surfaceAlphaOverride ?: skin.cardSurfaceAlpha
    val tintColor = skin.cardBaseColor.copy(alpha = surfaceAlpha)

    val borderBrush = if (accentBorderColor != null) {
        Brush.verticalGradient(
            listOf(
                accentBorderColor.copy(alpha = 0.65f),
                accentBorderColor.copy(alpha = 0.18f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = skin.cardBorderAlpha * 1.15f),
                Color.White.copy(alpha = skin.cardBorderAlpha * 0.30f)
            )
        )
    }

    val blurModifier = if (skin.useHazeBlur && hazeState != null) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = skin.canvasColor,
                tint = HazeTint(tintColor),
                blurRadius = skin.hazeBlurRadius,
                noiseFactor = if (skin.showHudGrid) 0.04f else 0.02f
            )
        )
    } else {
        Modifier.background(
            brush = Brush.verticalGradient(
                listOf(
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = surfaceAlpha),
                    tintColor
                )
            )
        )
    }

    Box(
        modifier = modifier
            .clip(resolvedShape)
            .then(blurModifier)
            .border(width = skin.borderWidthDp, brush = borderBrush, shape = resolvedShape),
        content = content
    )
}

fun Modifier.springClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "spring_press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}
