package com.echocycle.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.composables.icons.lucide.R as LucideR
import com.echocycle.app.model.PackEmblem

@DrawableRes
fun PackEmblem.toLucideRes(): Int = when (this) {
    PackEmblem.NEEDLE -> LucideR.drawable.lucide_ic_sword
    PackEmblem.GRUB -> LucideR.drawable.lucide_ic_bug
    PackEmblem.FLEA -> LucideR.drawable.lucide_ic_sparkles
    PackEmblem.CROWN -> LucideR.drawable.lucide_ic_crown
    PackEmblem.GAMEPAD -> LucideR.drawable.lucide_ic_gamepad_2
    PackEmblem.FLAME -> LucideR.drawable.lucide_ic_flame
    PackEmblem.BELL -> LucideR.drawable.lucide_ic_bell_ring
    PackEmblem.DISC -> LucideR.drawable.lucide_ic_disc_3
    PackEmblem.HEADPHONES -> LucideR.drawable.lucide_ic_headphones
    PackEmblem.FEATHER -> LucideR.drawable.lucide_ic_feather
}

data class SwatchColor(
    val name: String,
    val hex: Long
) {
    val color: Color get() = Color(hex)
}

val PresetPackSwatches = listOf(
    SwatchColor("Carmesí Hornet", 0xFFFF3B5CL),
    SwatchColor("Verde Gusano", 0xFF22C55EL),
    SwatchColor("Ámbar Pulga", 0xFFF59E0BL),
    SwatchColor("Alma Cian", 0xFF38BDF8L),
    SwatchColor("Vacío Violeta", 0xFF8B5CF6L),
    SwatchColor("Oro Radiante", 0xFFFACC15L),
    SwatchColor("Rosa Coral", 0xFFFB7185L),
    SwatchColor("Cobalto Profundo", 0xFF3B82F6L)
)
