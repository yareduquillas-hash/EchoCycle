package com.echocycle.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.echocycle.app.model.AppSkin
import com.materialkolor.PaletteStyle
import dev.chrisbanes.haze.HazeState

@Immutable
data class EchoSkinSpec(
    val skin: AppSkin,
    val paletteStyle: PaletteStyle,
    val canvasColor: Color,
    val cardBaseColor: Color,
    val cardCornerDp: Dp,
    val pillCornerDp: Dp,
    val heroCornerDp: Dp,
    val useHazeBlur: Boolean,
    val hazeBlurRadius: Dp,
    val cardSurfaceAlpha: Float,
    val cardBorderAlpha: Float,
    val borderWidthDp: Dp,
    val orbScaleDamping: Float,
    val orbScaleStiffness: Float,
    val ambientGlowAlpha: Float,
    val showHudGrid: Boolean
)

fun AppSkin.toSpec(): EchoSkinSpec = when (this) {
    AppSkin.GEMINI_SILK -> EchoSkinSpec(
        skin = this,
        paletteStyle = PaletteStyle.Vibrant,
        canvasColor = Color(0xFF070911),
        cardBaseColor = Color(0xFF141827),
        cardCornerDp = 24.dp,
        pillCornerDp = 20.dp,
        heroCornerDp = 32.dp,
        useHazeBlur = true,
        hazeBlurRadius = 22.dp,
        cardSurfaceAlpha = 0.56f,
        cardBorderAlpha = 0.16f,
        borderWidthDp = 1.dp,
        orbScaleDamping = 0.62f,
        orbScaleStiffness = 320f,
        ambientGlowAlpha = 0.42f,
        showHudGrid = false
    )

    AppSkin.M3_ARCADE -> EchoSkinSpec(
        skin = this,
        paletteStyle = PaletteStyle.Expressive,
        canvasColor = Color(0xFF12101C),
        cardBaseColor = Color(0xFF1E1A2E),
        cardCornerDp = 28.dp,
        pillCornerDp = 18.dp,
        heroCornerDp = 36.dp,
        useHazeBlur = false,
        hazeBlurRadius = 0.dp,
        cardSurfaceAlpha = 0.94f,
        cardBorderAlpha = 0.34f,
        borderWidthDp = 1.5.dp,
        orbScaleDamping = 0.44f,
        orbScaleStiffness = 460f,
        ambientGlowAlpha = 0.30f,
        showHudGrid = false
    )

    AppSkin.LIQUID_GLASS_HUD -> EchoSkinSpec(
        skin = this,
        paletteStyle = PaletteStyle.TonalSpot,
        canvasColor = Color(0xFF050810),
        cardBaseColor = Color(0xFF0E1626),
        cardCornerDp = 20.dp,
        pillCornerDp = 16.dp,
        heroCornerDp = 28.dp,
        useHazeBlur = true,
        hazeBlurRadius = 28.dp,
        cardSurfaceAlpha = 0.42f,
        cardBorderAlpha = 0.28f,
        borderWidthDp = 1.dp,
        orbScaleDamping = 0.72f,
        orbScaleStiffness = 380f,
        ambientGlowAlpha = 0.48f,
        showHudGrid = true
    )
}

val LocalEchoSkin = staticCompositionLocalOf { AppSkin.GEMINI_SILK.toSpec() }
val LocalHazeState = compositionLocalOf<HazeState?> { null }
