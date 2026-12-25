package com.echocycle.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR
import com.echocycle.app.model.AppSkin
import com.echocycle.app.model.ChannelType
import com.echocycle.app.system.OemCompatibilityHelper
import com.echocycle.app.system.OemTipAction
import com.echocycle.app.ui.EchoUiState
import com.echocycle.app.ui.components.SkinSurface
import com.echocycle.app.ui.components.springClickable
import com.echocycle.app.ui.theme.EchoMonoFamily
import com.echocycle.app.ui.theme.toSpec
import com.kyant.capsule.ContinuousRoundedRectangle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsAndOemScreen(
    uiState: EchoUiState,
    contentPadding: PaddingValues,
    onSelectSkin: (AppSkin) -> Unit,
    onSetSkipWhenSilent: (Boolean) -> Unit,
    onSetDebounceMs: (Long) -> Unit,
    onRequestPhonePermission: () -> Unit,
    onRequestPostNotifPermission: () -> Unit,
    onRestoreOriginal: (ChannelType) -> Unit
) {
    val context = LocalContext.current
    val oemTips = OemCompatibilityHelper.getOemChecklist(uiState.oemBrand)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_title") {
            Column {
                Text(
                    text = "Ajustes",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Text(
                    text = "Interfaz intercambiable, permisos y compatibilidad ${uiState.oemBrand.displayName}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
        }

        // 1. Extensible Skin / UI Engine Picker
        item(key = "skin_header") {
            SettingsHeader(LucideR.drawable.lucide_ic_palette, "Interfaz (Skin Engine)")
        }
        items(AppSkin.entries, key = { it.name }) { skinOption ->
            val selected = uiState.echoState.selectedSkin == skinOption
            val previewSpec = skinOption.toSpec()
            SkinSurface(
                accentBorderColor = if (selected) MaterialTheme.colorScheme.primary else null,
                surfaceAlphaOverride = if (selected) 0.72f else 0.42f,
                modifier = Modifier
                    .fillMaxWidth()
                    .springClickable(pressedScale = 0.985f) { onSelectSkin(skinOption) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Mini visual swatch previewing that skin's geometry & glow
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(ContinuousRoundedRectangle(previewSpec.cardCornerDp.coerceAtMost(18.dp)))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        previewSpec.canvasColor,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(
                                when (skinOption) {
                                    AppSkin.GEMINI_SILK -> LucideR.drawable.lucide_ic_sparkles
                                    AppSkin.M3_ARCADE -> LucideR.drawable.lucide_ic_gamepad_2
                                    AppSkin.LIQUID_GLASS_HUD -> LucideR.drawable.lucide_ic_layers
                                }
                            ),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = skinOption.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Box(
                                modifier = Modifier
                                    .clip(ContinuousRoundedRectangle(50))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                        else Color.White.copy(alpha = 0.08f)
                                    )
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = skinOption.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.62f)
                                )
                            }
                        }
                        Text(
                            text = skinOption.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.64f)
                        )
                    }

                    Icon(
                        painter = painterResource(
                            if (selected) LucideR.drawable.lucide_ic_circle_check
                            else LucideR.drawable.lucide_ic_chevron_right
                        ),
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.36f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2. Permissions Checklist
        item(key = "perms_header") {
            SettingsHeader(LucideR.drawable.lucide_ic_shield_check, "Permisos nativos")
        }
        item(key = "perms_card") {
            SkinSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PermissionRow(
                        title = "Modificar ajustes del sistema",
                        subtitle = "Cambia el tono predeterminado de Android",
                        granted = uiState.permissions.canWriteSettings,
                        onAction = { OemCompatibilityHelper.openWriteSettings(context) }
                    )
                    PermissionRow(
                        title = "Acceso a notificaciones",
                        subtitle = "Detecta cuándo suena una notificación (100% offline)",
                        granted = uiState.permissions.notificationListenerEnabled,
                        onAction = { OemCompatibilityHelper.openNotificationListenerSettings(context) }
                    )
                    PermissionRow(
                        title = "Estado de llamadas (opcional)",
                        subtitle = "Necesario solo para rotar tono de llamadas",
                        granted = uiState.permissions.hasPhoneState,
                        onAction = onRequestPhonePermission
                    )
                    PermissionRow(
                        title = "Notificaciones de prueba",
                        subtitle = "Para usar el botón «Probar tono real»",
                        granted = uiState.permissions.hasPostNotifications,
                        onAction = onRequestPostNotifPermission
                    )
                }
            }
        }

        // 3. OEM Assistant (Samsung One UI / Xiaomi Redmi HyperOS)
        item(key = "oem_header") {
            SettingsHeader(LucideR.drawable.lucide_ic_smartphone, "Guía ${uiState.oemBrand.displayName}")
        }
        item(key = "oem_card") {
            SkinSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    oemTips.forEach { tip ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tip.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = tip.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(ContinuousRoundedRectangle(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                                    .springClickable {
                                        when (tip.action) {
                                            OemTipAction.BATTERY -> OemCompatibilityHelper.openBatterySettings(context)
                                            OemTipAction.XIAOMI_AUTOSTART -> OemCompatibilityHelper.openXiaomiAutostart(context)
                                            OemTipAction.APP_INFO -> OemCompatibilityHelper.openAppDetails(context)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = tip.actionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Native Behavior & Restore
        item(key = "behavior_header") {
            SettingsHeader(LucideR.drawable.lucide_ic_sliders_horizontal, "Comportamiento del sistema")
        }
        item(key = "behavior_card") {
            SkinSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Respetar silencio / No Molestar",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "No avanza la cola cuando el teléfono está silenciado o en vibración.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.62f)
                            )
                        }
                        Switch(
                            checked = uiState.echoState.skipWhenSilentOrDnd,
                            onCheckedChange = onSetSkipWhenSilent,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Cooldown anti-ráfaga",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = String.format("%.1fs", uiState.echoState.debounceMs / 1000f),
                                fontFamily = EchoMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = uiState.echoState.debounceMs.toFloat(),
                            onValueChange = { onSetDebounceMs(it.toLong()) },
                            valueRange = 500f..5000f,
                            steps = 8,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RestoreButton(
                            label = "Restaurar notif.",
                            hasBackup = uiState.echoState.originalNotificationUri != null,
                            modifier = Modifier.weight(1f),
                            onClick = { onRestoreOriginal(ChannelType.NOTIFICATION) }
                        )
                        RestoreButton(
                            label = "Restaurar llamadas",
                            hasBackup = uiState.echoState.originalRingtoneUri != null,
                            modifier = Modifier.weight(1f),
                            onClick = { onRestoreOriginal(ChannelType.CALL) }
                        )
                    }
                }
            }
        }

        // 5. Recent Rotation History
        if (uiState.echoState.recentHistory.isNotEmpty()) {
            item(key = "history_header") {
                SettingsHeader(LucideR.drawable.lucide_ic_audio_lines, "Historial reciente")
            }
            item(key = "history_card") {
                SkinSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.echoState.recentHistory.take(8).forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.clipName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${entry.packName} · ${entry.triggerSource}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.56f)
                                    )
                                }
                                Text(
                                    text = formatTime(entry.timestampMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHeader(iconRes: Int, title: String) {
    Row(
        modifier = Modifier.padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.90f)
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .springClickable(pressedScale = 0.985f, onClick = onAction),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(ContinuousRoundedRectangle(11.dp))
                .background(
                    if (granted) Color(0xFF22C55E).copy(alpha = 0.20f)
                    else Color(0xFFF59E0B).copy(alpha = 0.18f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(
                    if (granted) LucideR.drawable.lucide_ic_circle_check
                    else LucideR.drawable.lucide_ic_circle_alert
                ),
                contentDescription = null,
                tint = if (granted) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                modifier = Modifier.size(17.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.60f)
            )
        }
        Text(
            text = if (granted) "Listo" else "Activar",
            style = MaterialTheme.typography.labelMedium,
            color = if (granted) Color(0xFF4ADE80) else MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun RestoreButton(
    label: String,
    hasBackup: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(ContinuousRoundedRectangle(14.dp))
            .background(Color.White.copy(alpha = if (hasBackup) 0.10f else 0.04f))
            .springClickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(LucideR.drawable.lucide_ic_rotate_ccw),
            contentDescription = null,
            tint = Color.White.copy(alpha = if (hasBackup) 0.9f else 0.45f),
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = if (hasBackup) 0.9f else 0.45f)
        )
    }
}

private fun formatTime(timestampMs: Long): String {
    val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return sdf.format(Date(timestampMs))
}
