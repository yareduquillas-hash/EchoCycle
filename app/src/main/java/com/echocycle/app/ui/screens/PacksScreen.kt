package com.echocycle.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import com.echocycle.app.model.ChannelType
import com.echocycle.app.model.PackEmblem
import com.echocycle.app.model.SoundPack
import com.echocycle.app.ui.EchoUiState
import com.echocycle.app.ui.components.PresetPackSwatches
import com.echocycle.app.ui.components.SkinSurface
import com.echocycle.app.ui.components.springClickable
import com.echocycle.app.ui.components.toLucideRes
import com.echocycle.app.ui.theme.LocalEchoSkin
import com.kyant.capsule.ContinuousRoundedRectangle

@Composable
fun PacksScreen(
    uiState: EchoUiState,
    contentPadding: PaddingValues,
    onActivateAndViewPack: (SoundPack) -> Unit,
    onOpenNewPackDialog: () -> Unit,
    onEditPack: (SoundPack) -> Unit,
    onExportPack: (SoundPack) -> Unit,
    onImportZip: () -> Unit,
    onDeletePack: (String) -> Unit
) {
    val notifPacks = uiState.echoState.packsFor(ChannelType.NOTIFICATION)
    val callPacks = uiState.echoState.packsFor(ChannelType.CALL)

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
        item(key = "packs_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sound Packs",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Text(
                    text = "Crea packs distintos (Hornet, Gusanos, Pulgas) y compártelos en .zip con un toque.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.68f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(ContinuousRoundedRectangle(18.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.tertiary
                                    )
                                )
                            )
                            .springClickable { onOpenNewPackDialog() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(LucideR.drawable.lucide_ic_plus),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Nuevo pack",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                    SkinSurface(
                        shape = ContinuousRoundedRectangle(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .springClickable { onImportZip() }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(LucideR.drawable.lucide_ic_download),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Importar .zip",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        item(key = "notif_section") {
            SectionHeading(iconRes = LucideR.drawable.lucide_ic_bell, title = "Notificaciones")
        }

        items(notifPacks, key = { it.id }) { pack ->
            val isActive = uiState.echoState.activeNotificationPackId == pack.id
            PackGalleryCard(
                pack = pack,
                isActive = isActive,
                onActivate = { onActivateAndViewPack(pack) },
                onEdit = { onEditPack(pack) },
                onExport = { onExportPack(pack) },
                onDelete = { onDeletePack(pack.id) }
            )
        }

        item(key = "call_section") {
            SectionHeading(iconRes = LucideR.drawable.lucide_ic_phone, title = "Llamadas")
        }

        items(callPacks, key = { it.id }) { pack ->
            val isActive = uiState.echoState.activeCallPackId == pack.id
            PackGalleryCard(
                pack = pack,
                isActive = isActive,
                onActivate = { onActivateAndViewPack(pack) },
                onEdit = { onEditPack(pack) },
                onExport = { onExportPack(pack) },
                onDelete = { onDeletePack(pack.id) }
            )
        }
    }
}

@Composable
private fun SectionHeading(iconRes: Int, title: String) {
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
private fun PackGalleryCard(
    pack: SoundPack,
    isActive: Boolean,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val seed = Color(pack.seedColorHex)
    SkinSurface(
        accentBorderColor = if (isActive) seed else null,
        surfaceAlphaOverride = if (isActive) 0.66f else 0.44f,
        modifier = Modifier
            .fillMaxWidth()
            .springClickable(pressedScale = 0.985f, onClick = onActivate)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(ContinuousRoundedRectangle(15.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(seed, seed.copy(alpha = 0.55f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(pack.emblem.toLucideRes()),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = pack.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .clip(ContinuousRoundedRectangle(50))
                                    .background(seed.copy(alpha = 0.25f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Activo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = seed
                                )
                            }
                        }
                    }
                    Text(
                        text = if (pack.subtitle.isNotBlank()) {
                            "${pack.clips.size} audios · ${pack.subtitle}"
                        } else {
                            "${pack.clips.size} audios"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniActionPill(
                    iconRes = LucideR.drawable.lucide_ic_pencil,
                    label = "Editar",
                    onClick = onEdit,
                    modifier = Modifier.weight(1f)
                )
                MiniActionPill(
                    iconRes = LucideR.drawable.lucide_ic_share_2,
                    label = "Exportar",
                    onClick = onExport,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(ContinuousRoundedRectangle(12.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .springClickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(LucideR.drawable.lucide_ic_trash_2),
                        contentDescription = "Eliminar pack",
                        tint = Color(0xFFFCA5A5).copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniActionPill(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(ContinuousRoundedRectangle(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .springClickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.88f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackEditorSheet(
    editingPack: SoundPack?,
    defaultChannel: ChannelType,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        subtitle: String,
        emblem: PackEmblem,
        seedHex: Long,
        channel: ChannelType
    ) -> Unit
) {
    val skin = LocalEchoSkin.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editingPack) { mutableStateOf(editingPack?.name ?: "") }
    var subtitle by remember(editingPack) { mutableStateOf(editingPack?.subtitle ?: "") }
    var emblem by remember(editingPack) { mutableStateOf(editingPack?.emblem ?: PackEmblem.NEEDLE) }
    var seedHex by remember(editingPack) { mutableLongStateOf(editingPack?.seedColorHex ?: PresetPackSwatches.first().hex) }
    var channel by remember(editingPack, defaultChannel) {
        mutableStateOf(editingPack?.channelType ?: defaultChannel)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = skin.cardBaseColor.copy(alpha = 0.98f),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editingPack == null) "Crear Sound Pack" else "Editar Sound Pack",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre (ej: Gusanos HK)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = ContinuousRoundedRectangle(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(seedHex),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedLabelColor = Color(seedHex),
                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                )
            )

            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("Descripción corta (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = ContinuousRoundedRectangle(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(seedHex),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedLabelColor = Color(seedHex),
                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                )
            )

            if (editingPack == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChannelType.entries.forEach { ct ->
                        val selected = ct == channel
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(ContinuousRoundedRectangle(14.dp))
                                .background(
                                    if (selected) Color(seedHex).copy(alpha = 0.28f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) Color(seedHex) else Color.White.copy(alpha = 0.14f),
                                    shape = ContinuousRoundedRectangle(14.dp)
                                )
                                .springClickable { channel = ct },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ct.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Text(
                text = "Emblema",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.78f)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(PackEmblem.entries) { item ->
                    val selected = item == emblem
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(ContinuousRoundedRectangle(14.dp))
                            .background(if (selected) Color(seedHex) else Color.White.copy(alpha = 0.08f))
                            .springClickable { emblem = item },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(item.toLucideRes()),
                            contentDescription = item.label,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Text(
                text = "Color del aura",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.78f)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(PresetPackSwatches) { swatch ->
                    val selected = swatch.hex == seedHex
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(swatch.color)
                            .border(
                                width = if (selected) 3.dp else 0.dp,
                                color = Color.White,
                                shape = CircleShape
                            )
                            .springClickable { seedHex = swatch.hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                painter = painterResource(LucideR.drawable.lucide_ic_check),
                                contentDescription = swatch.name,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(ContinuousRoundedRectangle(18.dp))
                    .background(Color(seedHex))
                    .springClickable {
                        onSave(name, subtitle, emblem, seedHex, channel)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (editingPack == null) "Crear pack" else "Guardar cambios",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
            }
        }
    }
}
