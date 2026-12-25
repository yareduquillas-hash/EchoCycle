package com.echocycle.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR
import com.echocycle.app.model.ChannelType
import com.echocycle.app.model.RotationMode
import com.echocycle.app.model.SoundClip
import com.echocycle.app.model.SoundPack
import com.echocycle.app.system.PhoneSoundState
import com.echocycle.app.ui.EchoUiState
import com.echocycle.app.ui.components.LivingSoundOrb
import com.echocycle.app.ui.components.SkinSurface
import com.echocycle.app.ui.components.WaveformPill
import com.echocycle.app.ui.components.springClickable
import com.echocycle.app.ui.components.toLucideRes
import com.echocycle.app.ui.theme.EchoMonoFamily
import com.echocycle.app.ui.theme.LocalEchoSkin
import com.kyant.capsule.ContinuousRoundedRectangle
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun HomeScreen(
    uiState: EchoUiState,
    contentPadding: PaddingValues,
    onSelectChannel: (ChannelType) -> Unit,
    onToggleEnabled: (ChannelType) -> Unit,
    onActivatePack: (String) -> Unit,
    onOpenNewPack: () -> Unit,
    onRotateNow: () -> Unit,
    onTestNotification: () -> Unit,
    onPickAudioFiles: () -> Unit,
    onImportZip: () -> Unit,
    onExportActivePack: (SoundPack) -> Unit,
    onToggleRotationMode: () -> Unit,
    onSelectClipAsNext: (packId: String, index: Int) -> Unit,
    onTogglePreviewClip: (clipId: String, uri: String) -> Unit,
    onRemoveClip: (packId: String, clipId: String) -> Unit,
    onReorderClip: (packId: String, fromKey: Any, toKey: Any) -> Unit,
    onOpenSettings: () -> Unit
) {
    val skin = LocalEchoSkin.current
    val haptic = LocalHapticFeedback.current
    val activePack = uiState.activePack
    val lazyListState = rememberLazyListState()

    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        if (activePack != null) {
            onReorderClip(activePack.id, from.key, to.key)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val isMuted = uiState.permissions.soundState != PhoneSoundState.NORMAL
    val needsSetup = !uiState.permissions.allNotifReady ||
        (uiState.selectedChannel == ChannelType.CALL && !uiState.permissions.hasPhoneState)

    LazyColumn(
        state = lazyListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Minimal header bar
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(ContinuousRoundedRectangle(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.tertiary
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(LucideR.drawable.lucide_ic_sparkle),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "EchoCycle",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = uiState.oemBrand.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.58f)
                        )
                    }
                }

                // Live native sound mode badge
                SkinSurface(
                    shape = ContinuousRoundedRectangle(50),
                    accentBorderColor = if (isMuted) Color(0xFFF87171) else null,
                    surfaceAlphaOverride = 0.52f,
                    modifier = Modifier.springClickable {
                        if (needsSetup) onOpenSettings() else onRotateNow()
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isMuted) LucideR.drawable.lucide_ic_volume_x
                                else LucideR.drawable.lucide_ic_volume_2
                            ),
                            contentDescription = null,
                            tint = if (isMuted) Color(0xFFFCA5A5) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = uiState.permissions.soundState.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isMuted) Color(0xFFFECACA) else Color.White.copy(alpha = 0.90f)
                        )
                    }
                }
            }
        }

        // 2. Permission banner (compact, shown only if required permissions missing)
        if (needsSetup) {
            item(key = "perm_banner") {
                SkinSurface(
                    accentBorderColor = Color(0xFFF59E0B),
                    cornerRadiusOverride = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .springClickable { onOpenSettings() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(ContinuousRoundedRectangle(12.dp))
                                .background(Color(0xFFF59E0B).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(LucideR.drawable.lucide_ic_shield_alert),
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Configura los permisos del sistema",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Toca para activar Ajustes, Notificaciones y la guía de ${uiState.oemBrand.displayName}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                        Icon(
                            painter = painterResource(LucideR.drawable.lucide_ic_chevron_right),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 3. Sliding Channel Switcher (Notificaciones / Llamadas)
        item(key = "channel_switcher") {
            ChannelSegmentedBar(
                selected = uiState.selectedChannel,
                onSelect = onSelectChannel
            )
        }

        // 4. Pack Switcher Strip
        item(key = "pack_strip") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(uiState.channelPacks, key = { it.id }) { pack ->
                    val isSelected = pack.id == activePack?.id
                    val seedColor = Color(pack.seedColorHex)
                    val borderCol by animateColorAsState(
                        targetValue = if (isSelected) seedColor else Color.White.copy(alpha = 0.14f),
                        label = "pack_border"
                    )
                    SkinSurface(
                        shape = ContinuousRoundedRectangle(50),
                        accentBorderColor = if (isSelected) borderCol else null,
                        surfaceAlphaOverride = if (isSelected) 0.72f else 0.36f,
                        modifier = Modifier.springClickable { onActivatePack(pack.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(ContinuousRoundedRectangle(8.dp))
                                    .background(seedColor.copy(alpha = if (isSelected) 0.90f else 0.28f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(pack.emblem.toLucideRes()),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = pack.name.substringBefore(" · "),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                            Text(
                                text = "${pack.clips.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) seedColor else Color.White.copy(alpha = 0.45f)
                            )
                        }
                    }
                }

                item(key = "add_pack_chip") {
                    SkinSurface(
                        shape = ContinuousRoundedRectangle(50),
                        surfaceAlphaOverride = 0.28f,
                        modifier = Modifier.springClickable { onOpenNewPack() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(LucideR.drawable.lucide_ic_plus),
                                contentDescription = "Nuevo pack",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Nuevo",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // 5. Hero Centerpiece Card with LivingSoundOrb
        item(key = "hero_orb_card") {
            SkinSurface(
                shape = ContinuousRoundedRectangle(skin.heroCornerDp),
                accentBorderColor = if (uiState.isChannelEnabled) MaterialTheme.colorScheme.primary else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top status row + native toggle switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.isChannelEnabled) "ROTACIÓN ACTIVA" else "EN PAUSA",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.isChannelEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.50f)
                                }
                            )
                            Text(
                                text = activePack?.name ?: "Crea tu primer pack",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Switch(
                            checked = uiState.isChannelEnabled,
                            onCheckedChange = { onToggleEnabled(uiState.selectedChannel) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = Color.White.copy(alpha = 0.72f),
                                uncheckedTrackColor = Color.White.copy(alpha = 0.14f)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LivingSoundOrb(
                        emblem = activePack?.emblem ?: com.echocycle.app.model.PackEmblem.NEEDLE,
                        isActive = uiState.isChannelEnabled,
                        isMuted = isMuted,
                        pulseToken = uiState.rotationPulseToken,
                        onTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (activePack != null && activePack.clips.isNotEmpty()) {
                                onRotateNow()
                            } else {
                                onPickAudioFiles()
                            }
                        },
                        size = 158.dp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val nextClip = activePack?.activeClip
                    Text(
                        text = if (uiState.selectedChannel == ChannelType.NOTIFICATION) {
                            "PRÓXIMO TONO EN EL SISTEMA"
                        } else {
                            "PRÓXIMO RINGTONE EN EL SISTEMA"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.52f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    AnimatedContent(
                        targetState = nextClip?.displayName ?: "Sin audios todavía",
                        transitionSpec = {
                            (fadeIn() + scaleIn(initialScale = 0.90f)) togetherWith
                                (fadeOut() + scaleOut(targetScale = 1.04f))
                        },
                        label = "active_clip_title"
                    ) { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!activePack?.subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = activePack!!.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.62f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val primaryBtnShape = ContinuousRoundedRectangle(skin.pillCornerDp)
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(46.dp)
                                .clip(primaryBtnShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.tertiary
                                        )
                                    )
                                )
                                .springClickable(enabled = !uiState.isImporting) {
                                    if (uiState.selectedChannel == ChannelType.NOTIFICATION) {
                                        if (nextClip == null) onPickAudioFiles() else onTestNotification()
                                    } else {
                                        if (nextClip == null) onPickAudioFiles() else onRotateNow()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.isImporting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            when {
                                                nextClip == null -> LucideR.drawable.lucide_ic_folder_plus
                                                uiState.selectedChannel == ChannelType.NOTIFICATION -> LucideR.drawable.lucide_ic_zap
                                                else -> LucideR.drawable.lucide_ic_refresh_cw
                                            }
                                        ),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = when {
                                            nextClip == null -> "Elegir audios"
                                            uiState.selectedChannel == ChannelType.NOTIFICATION -> "Probar tono real"
                                            else -> "Rotar ahora"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        SkinSurface(
                            shape = primaryBtnShape,
                            surfaceAlphaOverride = 0.56f,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .springClickable { onPickAudioFiles() }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(LucideR.drawable.lucide_ic_plus),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Audios",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Compact telemetry strip
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${uiState.echoState.totalRotations} rotaciones",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.48f)
                        )
                        Text(
                            text = "Silencio 100% nativo",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.48f)
                        )
                    }
                }
            }
        }

        // 6. Queue header
        item(key = "queue_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 2.dp, end = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Cola de sonidos",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    if (activePack != null && activePack.clips.isNotEmpty()) {
                        Text(
                            text = "${activePack.currentIndex + 1}/${activePack.clips.size}",
                            fontFamily = EchoMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Mode chip
                    SkinSurface(
                        shape = ContinuousRoundedRectangle(50),
                        surfaceAlphaOverride = 0.48f,
                        modifier = Modifier.springClickable { onToggleRotationMode() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (uiState.echoState.rotationMode == RotationMode.SHUFFLE_BAG) {
                                        LucideR.drawable.lucide_ic_shuffle
                                    } else {
                                        LucideR.drawable.lucide_ic_repeat
                                    }
                                ),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (uiState.echoState.rotationMode == RotationMode.SHUFFLE_BAG) {
                                    "Aleatorio"
                                } else {
                                    "En orden"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }

                    if (activePack != null && activePack.clips.isNotEmpty()) {
                        SkinSurface(
                            shape = ContinuousRoundedRectangle(50),
                            surfaceAlphaOverride = 0.48f,
                            modifier = Modifier.springClickable { onExportActivePack(activePack) }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(LucideR.drawable.lucide_ic_share_2),
                                    contentDescription = "Compartir pack",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Reorderable clip items OR tactile empty state
        if (activePack == null || activePack.clips.isEmpty()) {
            item(key = "empty_queue_card") {
                SkinSurface(
                    cornerRadiusOverride = 24.dp,
                    surfaceAlphaOverride = 0.38f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(ContinuousRoundedRectangle(16.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(LucideR.drawable.lucide_ic_music),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "Carga tus voces de ${activePack?.name?.substringBefore(" · ") ?: "tu juego"}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Selecciona varios archivos .mp3, .ogg o .wav a la vez, o importa un paquete .zip que te compartieron.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f),
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            SkinSurface(
                                shape = ContinuousRoundedRectangle(50),
                                accentBorderColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.springClickable { onPickAudioFiles() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(LucideR.drawable.lucide_ic_plus),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Agregar audios",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                            SkinSurface(
                                shape = ContinuousRoundedRectangle(50),
                                modifier = Modifier.springClickable { onImportZip() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(LucideR.drawable.lucide_ic_download),
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Importar .zip",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                items = activePack.clips,
                key = { _, clip -> clip.id }
            ) { index, clip ->
                ReorderableItem(reorderableState, key = clip.id) { isDragging ->
                    ClipQueueRow(
                        index = index,
                        clip = clip,
                        isNext = index == activePack.currentIndex,
                        isPlaying = uiState.playingClipId == clip.id,
                        isDragging = isDragging,
                        dragHandleModifier = Modifier.draggableHandle(
                            onDragStarted = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        ),
                        onSelect = { onSelectClipAsNext(activePack.id, index) },
                        onTogglePreview = { onTogglePreviewClip(clip.id, clip.mediaStoreUri) },
                        onDelete = { onRemoveClip(activePack.id, clip.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelSegmentedBar(
    selected: ChannelType,
    onSelect: (ChannelType) -> Unit
) {
    SkinSurface(
        shape = ContinuousRoundedRectangle(22.dp),
        surfaceAlphaOverride = 0.44f,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val halfWidth = maxWidth / 2
            val indicatorOffset by animateDpAsState(
                targetValue = if (selected == ChannelType.NOTIFICATION) 0.dp else halfWidth,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "channel_indicator"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(halfWidth)
                    .fillMaxHeight()
                    .clip(ContinuousRoundedRectangle(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                ChannelTabButton(
                    iconRes = LucideR.drawable.lucide_ic_bell,
                    label = "Notificaciones",
                    selected = selected == ChannelType.NOTIFICATION,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelect(ChannelType.NOTIFICATION) }
                )
                ChannelTabButton(
                    iconRes = LucideR.drawable.lucide_ic_phone,
                    label = "Llamadas",
                    selected = selected == ChannelType.CALL,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelect(ChannelType.CALL) }
                )
            }
        }
    }
}

@Composable
private fun ChannelTabButton(
    iconRes: Int,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .springClickable(pressedScale = 0.97f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.62f)
            )
        }
    }
}

@Composable
private fun ClipQueueRow(
    index: Int,
    clip: SoundClip,
    isNext: Boolean,
    isPlaying: Boolean,
    isDragging: Boolean,
    dragHandleModifier: Modifier,
    onSelect: () -> Unit,
    onTogglePreview: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    SkinSurface(
        cornerRadiusOverride = 20.dp,
        accentBorderColor = when {
            isDragging -> Color.White.copy(alpha = 0.7f)
            isNext -> accent
            else -> null
        },
        surfaceAlphaOverride = when {
            isDragging -> 0.85f
            isNext -> 0.68f
            else -> 0.44f
        },
        modifier = Modifier
            .fillMaxWidth()
            .springClickable(pressedScale = 0.985f, onClick = onSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Reorder grip handle
            Box(
                modifier = dragHandleModifier
                    .size(26.dp)
                    .clip(ContinuousRoundedRectangle(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(LucideR.drawable.lucide_ic_grip_vertical),
                    contentDescription = "Arrastrar",
                    tint = Color.White.copy(alpha = if (isDragging) 0.95f else 0.40f),
                    modifier = Modifier.size(16.dp)
                )
            }

            // Monospace order badge
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(ContinuousRoundedRectangle(10.dp))
                    .background(if (isNext) accent else Color.White.copy(alpha = 0.09f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}",
                    fontFamily = EchoMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color.White
                )
            }

            // Title + duration/badge
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = clip.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isNext) {
                        Text(
                            text = "Siguiente",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                    if (clip.durationMs > 0L) {
                        Text(
                            text = formatDuration(clip.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.48f)
                        )
                    }
                }
            }

            // Waveform mini preview
            WaveformPill(
                bars = clip.waveformBars,
                isActive = isNext,
                isPlaying = isPlaying
            )

            // Play / Stop button
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(ContinuousRoundedRectangle(11.dp))
                    .background(
                        if (isPlaying) accent else Color.White.copy(alpha = 0.10f)
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.12f),
                        shape = ContinuousRoundedRectangle(11.dp)
                    )
                    .springClickable(onClick = onTogglePreview),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        if (isPlaying) LucideR.drawable.lucide_ic_square else LucideR.drawable.lucide_ic_play
                    ),
                    contentDescription = if (isPlaying) "Detener" else "Escuchar",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }

            // Delete button
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(ContinuousRoundedRectangle(10.dp))
                    .springClickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(LucideR.drawable.lucide_ic_trash_2),
                    contentDescription = "Eliminar audio",
                    tint = Color.White.copy(alpha = 0.48f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000.0).toFloat()
    return if (totalSec < 10f) {
        String.format("%.1fs", totalSec)
    } else {
        val mins = (durationMs / 60_000L)
        val secs = (durationMs % 60_000L) / 1000L
        if (mins > 0) "${mins}:${secs.toString().padStart(2, '0')}" else "${secs}s"
    }
}
