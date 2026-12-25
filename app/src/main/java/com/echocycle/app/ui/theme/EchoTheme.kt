package com.echocycle.app.ui.theme

import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.echocycle.app.model.AppSkin
import com.kyant.capsule.ContinuousRoundedRectangle
import com.materialkolor.DynamicMaterialTheme

@Composable
fun EchoTheme(
    seedColor: Color,
    skin: AppSkin,
    content: @Composable () -> Unit
) {
    val spec = remember(skin) { skin.toSpec() }
    val continuousShapes = remember(spec.cardCornerDp, spec.pillCornerDp, spec.heroCornerDp) {
        Shapes(
            extraSmall = ContinuousRoundedRectangle(10.dp),
            small = ContinuousRoundedRectangle(spec.pillCornerDp),
            medium = ContinuousRoundedRectangle(spec.cardCornerDp),
            large = ContinuousRoundedRectangle(spec.heroCornerDp),
            extraLarge = ContinuousRoundedRectangle(36.dp)
        )
    }

    DynamicMaterialTheme(
        seedColor = seedColor,
        isDark = true,
        style = spec.paletteStyle,
        animate = true,
        shapes = continuousShapes,
        typography = EchoTypography
    ) {
        CompositionLocalProvider(LocalEchoSkin provides spec) {
            content()
        }
    }
}
